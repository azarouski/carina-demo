package com.zebrunner.carina.demo.mcloud;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ISuite;
import org.testng.ISuiteListener;

import com.zebrunner.carina.utils.R;
import com.zebrunner.carina.webdriver.config.WebDriverConfiguration;

/**
 * Points the suite at the MCloud farm of {@link McloudConfig}; does nothing when the farm is not configured, so the
 * suites keep running against the {@code selenium_url} of the Carina configuration.
 * <p>
 * Parameters of the suite:
 * <ul>
 * <li>{@code mcloud.required}: {@code true} fails the suite when the farm is not configured;</li>
 * <li>{@code mcloud.capabilities}: the capabilities of the suite, {@code name=value;name=value}, e.g.
 * {@code platformName=Android;app=https://.../app.apk}; a {@code capabilities.<name>} of the configuration
 * ({@code -Dcapabilities.<name>=...}) wins;</li>
 * <li>{@code mcloud.pool}: the device filters of the suite, see {@link McloudConfig.Pool}.</li>
 * </ul>
 * The capabilities and the URL are set for the whole JVM: run the suites of one platform at a time.
 */
public class McloudListener implements ISuiteListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    private static final String CAPABILITIES_PREFIX = "capabilities.";
    private static final Pattern READY = Pattern.compile("\"ready\"\\s*:\\s*(true|false)");

    @Override
    public void onStart(ISuite suite) {
        if (!McloudConfig.isConfigured()) {
            if (Boolean.parseBoolean(suite.getParameter("mcloud.required"))) {
                throw new IllegalStateException("The suite '" + suite.getName() + "' needs an MCloud farm: set MCLOUD_URL and MCLOUD_TOKEN, "
                        + "see the README (Run the mobile tests on a Zebrunner MCloud farm)");
            }
            LOGGER.info("MCloud farm is not configured (MCLOUD_URL), the selenium_url of the configuration is used.");
            return;
        }
        String hubUrl = McloudConfig.getHubUrl();
        R.CONFIG.put(WebDriverConfiguration.Parameter.SELENIUM_URL.getKey(), hubUrl);
        LOGGER.info("MCloud grid: {}", McloudConfig.getMaskedHubUrl());
        checkHub(hubUrl);

        Map<String, String> capabilities = new LinkedHashMap<>(parseCapabilities(suite.getParameter("mcloud.capabilities")));
        Optional.ofNullable(suite.getParameter("mcloud.pool")).filter(StringUtils::isNotBlank).map(McloudConfig.Pool::of).ifPresent(pool -> {
            capabilities.putIfAbsent("platformName", pool.getPlatformName());
            pool.getDeviceName().ifPresent(v -> capabilities.put("deviceName", v));
            pool.getUdid().ifPresent(v -> capabilities.put("udid", v));
            pool.getPlatformVersion().ifPresent(v -> capabilities.put("platformVersion", v));
        });
        capabilities.forEach((name, value) -> {
            String key = CAPABILITIES_PREFIX + name;
            if (StringUtils.isBlank(R.CONFIG.get(key))) {
                R.CONFIG.put(key, value);
                LOGGER.info("MCloud capability of the suite: {}={}", name, value);
            }
        });
    }

    static Map<String, String> parseCapabilities(String value) {
        Map<String, String> capabilities = new LinkedHashMap<>();
        for (String pair : StringUtils.defaultString(value).split(";")) {
            if (StringUtils.isBlank(pair)) {
                continue;
            }
            String[] nameValue = pair.split("=", 2);
            if (nameValue.length != 2 || StringUtils.isAnyBlank(nameValue)) {
                throw new IllegalArgumentException("Invalid mcloud.capabilities entry '" + pair + "', expected name=value");
            }
            capabilities.put(nameValue[0].trim(), nameValue[1].trim());
        }
        return capabilities;
    }

    /**
     * Fails fast on a refused token; any other problem (e.g. a certificate of a private CA, which the WebDriver client
     * accepts) is only logged.
     */
    private static void checkHub(String hubUrl) {
        URI uri = URI.create(hubUrl + "/status");
        String userInfo = uri.getUserInfo();
        try {
            URI plain = new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), uri.getPath(), null, null);
            HttpRequest request = HttpRequest.newBuilder(plain)
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(userInfo.getBytes(StandardCharsets.UTF_8)))
                    .GET()
                    .build();
            HttpResponse<String> response = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new IllegalStateException("MCloud grid refused the access token (HTTP " + response.statusCode()
                        + "): check MCLOUD_TOKEN, an access token of your STF user (Settings, Keys)");
            }
            Matcher ready = READY.matcher(response.body());
            LOGGER.info("MCloud grid status: HTTP {}, ready: {}", response.statusCode(), ready.find() ? ready.group(1) : "unknown");
        } catch (IOException | java.net.URISyntaxException e) {
            LOGGER.warn("MCloud grid status is not available: {}", McloudConfig.mask(e.toString()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
