package com.zebrunner.carina.demo.mcloud;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;

/**
 * Settings of a Zebrunner MCloud device farm, kept out of the repository.
 * <p>
 * Every setting is looked up in this order: the system property ({@code -Dmcloud.url=...}), the environment variable
 * ({@code MCLOUD_URL}), the properties file {@code ~/.config/carina-demo/farm.properties} (another file:
 * {@code -Dmcloud.config} or {@code MCLOUD_CONFIG}). The environment variable of a setting is its name in upper case
 * with {@code _} between the words: {@code mcloud.android.real.deviceName} is {@code MCLOUD_ANDROID_REAL_DEVICE_NAME}.
 */
public final class McloudConfig {

    public static final String URL = "mcloud.url";
    public static final String USER = "mcloud.user";
    public static final String TOKEN = "mcloud.token";
    public static final String CONFIG = "mcloud.config";

    private static final String DEFAULT_USER = "carina";
    private static final String HUB_PATH = "/mcloud/wd/hub";
    private static final Path DEFAULT_CONFIG = Paths.get(System.getProperty("user.home"), ".config", "carina-demo", "farm.properties");

    private static final Properties FILE = loadFile();

    private McloudConfig() {
    }

    /**
     * Device pools: the device filters of a group of tests.
     */
    public enum Pool {
        /** Any Android device of the farm, the dummies included. */
        ANDROID("android", "Android", null),
        /** Android devices that run real apps and Chrome (no dummies); the filters of {@link #ANDROID} by default. */
        ANDROID_REAL("android.real", "Android", ANDROID),
        /** iOS devices. */
        IOS("ios", "iOS", null);

        private final String key;
        private final String platformName;
        private final Pool fallback;

        Pool(String key, String platformName, Pool fallback) {
            this.key = key;
            this.platformName = platformName;
            this.fallback = fallback;
        }

        public String getKey() {
            return key;
        }

        public String getPlatformName() {
            return platformName;
        }

        /** {@code appium:deviceName} filter: one name or a comma separated list. */
        public Optional<String> getDeviceName() {
            return filter("deviceName");
        }

        /** {@code appium:udid} filter: one udid or a comma separated list. */
        public Optional<String> getUdid() {
            return filter("udid");
        }

        /** {@code appium:platformVersion} filter of mcloud-grid: {@code 14}, {@code 12-14}, {@code 13+}, {@code 13,15}. */
        public Optional<String> getPlatformVersion() {
            return filter("platformVersion");
        }

        private Optional<String> filter(String name) {
            Optional<String> value = get("mcloud." + key + "." + name);
            if (value.isEmpty() && fallback != null) {
                return fallback.filter(name);
            }
            return value;
        }

        public static Pool of(String key) {
            return Arrays.stream(values())
                    .filter(p -> p.key.equalsIgnoreCase(key.trim()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown MCloud device pool: '" + key + "', expected one of "
                            + Arrays.stream(values()).map(p -> p.key).collect(Collectors.joining(", "))));
        }
    }

    public static boolean isConfigured() {
        return get(URL).isPresent();
    }

    /**
     * @return the hub URL with the access token as its user info: {@code https://carina:<token>@mcloud.example.com/mcloud/wd/hub}
     */
    public static String getHubUrl() {
        String url = get(URL).orElseThrow(() -> new IllegalStateException(
                "MCloud farm is not configured: set MCLOUD_URL and MCLOUD_TOKEN (or mcloud.url and mcloud.token in " + configPath() + ")"));
        URI uri;
        try {
            uri = URI.create(StringUtils.removeEnd(url, "/"));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid MCloud URL: expected https://<host>[:<port>][/mcloud/wd/hub]");
        }
        if (uri.getScheme() == null || uri.getHost() == null) {
            throw new IllegalStateException("Invalid MCloud URL: expected https://<host>[:<port>][/mcloud/wd/hub]");
        }
        String path = StringUtils.defaultString(uri.getRawPath());
        if (!path.endsWith("/wd/hub")) {
            path = path + HUB_PATH;
        }
        String userInfo = uri.getRawUserInfo();
        Optional<String> token = get(TOKEN);
        if (token.isPresent()) {
            userInfo = encode(get(USER).orElse(DEFAULT_USER)) + ":" + encode(token.get());
        }
        if (userInfo == null) {
            throw new IllegalStateException("MCloud access token is not set: set MCLOUD_TOKEN (an access token of your STF user, Settings, Keys)");
        }
        String hostPort = uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        return uri.getScheme() + "://" + userInfo + "@" + hostPort + path;
    }

    /**
     * @return the hub URL without the token and the host (the address of a farm is private too), for the logs
     */
    public static String getMaskedHubUrl() {
        return mask(getHubUrl());
    }

    /**
     * Hides the token and the host of the farm in a text, e.g. in an error message.
     */
    public static String mask(String text) {
        if (text == null) {
            return null;
        }
        String masked = text.replaceAll("://[^@/\\s]*@", "://***@");
        Optional<String> host = get(URL).map(url -> URI.create(url.replaceFirst("^(\\w+://)[^@/]*@", "$1")).getHost());
        return host.filter(StringUtils::isNotBlank).map(h -> masked.replace(h, "<mcloud host>")).orElse(masked);
    }

    public static Optional<String> get(String key) {
        String value = System.getProperty(key);
        if (StringUtils.isBlank(value)) {
            value = System.getenv(toEnv(key));
        }
        if (StringUtils.isBlank(value)) {
            value = FILE.getProperty(key);
        }
        return StringUtils.isBlank(value) ? Optional.empty() : Optional.of(value.trim());
    }

    public static List<String> split(String list) {
        return Arrays.stream(StringUtils.defaultString(list).split(","))
                .map(String::trim)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.toList());
    }

    /**
     * {@code mcloud.android.real.deviceName} to {@code MCLOUD_ANDROID_REAL_DEVICE_NAME}.
     */
    static String toEnv(String key) {
        return key.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replace('.', '_')
                .toUpperCase(Locale.ROOT);
    }

    static Path configPath() {
        String path = System.getProperty(CONFIG);
        if (StringUtils.isBlank(path)) {
            path = System.getenv(toEnv(CONFIG));
        }
        return StringUtils.isBlank(path) ? DEFAULT_CONFIG : Paths.get(path.trim().replaceFirst("^~", System.getProperty("user.home")));
    }

    private static Properties loadFile() {
        Properties properties = new Properties();
        Path path = configPath();
        if (Files.isRegularFile(path)) {
            try (InputStream stream = Files.newInputStream(path)) {
                properties.load(stream);
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read the MCloud settings of " + path, e);
            }
        }
        return properties;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
