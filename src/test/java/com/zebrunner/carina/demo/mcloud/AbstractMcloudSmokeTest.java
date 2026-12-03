package com.zebrunner.carina.demo.mcloud;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.invoke.MethodHandles;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

import javax.imageio.ImageIO;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WrapsDriver;
import org.openqa.selenium.support.decorators.Decorated;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.SkipException;

import com.zebrunner.carina.core.IAbstractTest;
import com.zebrunner.carina.utils.R;
import com.zebrunner.carina.webdriver.config.WebDriverConfiguration;

import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.options.XCUITestOptions;

/**
 * Base of the MCloud smoke tests: every test starts its own session with explicit W3C capabilities (the platform,
 * the device filters of its {@link McloudConfig.Pool} and what the test needs), so the tests do not depend on the
 * capabilities of the Carina configuration nor on the names of the devices.
 */
public abstract class AbstractMcloudSmokeTest implements IAbstractTest {
    protected static final Logger LOGGER = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
    protected static final Duration WAIT = Duration.ofSeconds(20);
    protected static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n' };
    /** The package of the fake app every Android dummy of mcloud-dummy shows. */
    protected static final String DUMMY_PACKAGE = "com.zebrunner.dummy";
    /** Bounds the wait of a new session in the queue of the grid (the grid waits up to 10 minutes by default). */
    protected static final int NEW_SESSION_READ_TIMEOUT = 300;

    protected UiAutomator2Options androidOptions(McloudConfig.Pool pool) {
        UiAutomator2Options options = new UiAutomator2Options();
        applyFilters(options, pool);
        return options;
    }

    protected XCUITestOptions iosOptions() {
        XCUITestOptions options = new XCUITestOptions();
        applyFilters(options, McloudConfig.Pool.IOS);
        return options;
    }

    private static void applyFilters(MutableCapabilities options, McloudConfig.Pool pool) {
        options.setCapability("platformName", pool.getPlatformName());
        pool.getDeviceName().ifPresent(v -> options.setCapability("appium:deviceName", v));
        pool.getUdid().ifPresent(v -> options.setCapability("appium:udid", v));
        pool.getPlatformVersion().ifPresent(v -> options.setCapability("appium:platformVersion", v));
    }

    /**
     * Starts a session (Carina quits it after the test).
     */
    protected WebDriver startSession(String name, Capabilities capabilities) {
        if (StringUtils.isBlank(R.CONFIG.get(WebDriverConfiguration.Parameter.SELENIUM_URL.getKey()))) {
            throw new IllegalStateException("No grid: set MCLOUD_URL and MCLOUD_TOKEN, see the README");
        }
        R.CONFIG.put(WebDriverConfiguration.Parameter.READ_TIMEOUT.getKey(), String.valueOf(NEW_SESSION_READ_TIMEOUT), true);
        long start = System.currentTimeMillis();
        WebDriver driver = getDriver(name, capabilities);
        Capabilities actual = sessionCapabilities(driver);
        LOGGER.info("Session '{}' started in {} s on {} {} ({})", name, (System.currentTimeMillis() - start) / 1000,
                actual.getPlatformName(), capability(actual, "platformVersion"), deviceName(driver));
        return driver;
    }

    /**
     * @return the driver without the listeners of Carina, with all the interfaces of the Appium driver
     */
    @SuppressWarnings("unchecked")
    protected static <T extends WebDriver> T pure(WebDriver driver) {
        WebDriver original = driver;
        while (true) {
            if (original instanceof Decorated<?>) {
                original = (WebDriver) ((Decorated<?>) original).getOriginal();
            } else if (original instanceof WrapsDriver) {
                original = ((WrapsDriver) original).getWrappedDriver();
            } else {
                return (T) original;
            }
        }
    }

    protected static Capabilities sessionCapabilities(WebDriver driver) {
        return ((HasCapabilities) pure(driver)).getCapabilities();
    }

    /**
     * @return the capability of the session with or without the {@code appium:} prefix, or an empty string
     */
    protected static String capability(Capabilities capabilities, String... names) {
        for (String name : names) {
            for (String key : new String[] { name, "appium:" + name }) {
                Object value = capabilities.getCapability(key);
                if (value != null && StringUtils.isNotBlank(value.toString())) {
                    return value.toString();
                }
            }
        }
        return "";
    }

    /**
     * @return the name of the device in the farm: the {@code deviceName} of the node of the grid
     *         ({@code zebrunner:slotCapabilities}); Appium of Android answers the serial as {@code deviceName}
     */
    protected static String deviceName(WebDriver driver) {
        Capabilities caps = sessionCapabilities(driver);
        Object slot = caps.getCapability("zebrunner:slotCapabilities");
        if (slot instanceof Map && ((Map<?, ?>) slot).get("deviceName") != null) {
            return ((Map<?, ?>) slot).get("deviceName").toString();
        }
        return capability(caps, "deviceName");
    }

    protected static String udid(WebDriver driver) {
        return capability(sessionCapabilities(driver), "udid", "deviceUDID");
    }

    protected static WebDriverWait waitFor(WebDriver driver) {
        return new WebDriverWait(pure(driver), WAIT);
    }

    protected static BufferedImage assertPngScreenshot(WebDriver driver) {
        byte[] png = ((TakesScreenshot) pure(driver)).getScreenshotAs(OutputType.BYTES);
        Assert.assertTrue(png.length > PNG_SIGNATURE.length, "The screenshot is empty");
        Assert.assertEquals(Arrays.copyOf(png, PNG_SIGNATURE.length), PNG_SIGNATURE, "The screenshot is not a PNG");
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            Assert.assertNotNull(image, "The screenshot can't be decoded");
            Assert.assertTrue(image.getWidth() > 0 && image.getHeight() > 0, "The screenshot has no pixels");
            LOGGER.info("Screenshot: {}x{}, {} bytes", image.getWidth(), image.getHeight(), png.length);
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Checks the device of the session: its platform, version and udid, and that it is one of the filters of the pool.
     */
    protected static void assertSessionDevice(WebDriver driver, McloudConfig.Pool pool) {
        Capabilities caps = sessionCapabilities(driver);
        LOGGER.info("Session capabilities: platformName={}, platformVersion={}, deviceName={}", caps.getPlatformName(),
                capability(caps, "platformVersion"), deviceName(driver));
        Assert.assertTrue(StringUtils.equalsIgnoreCase(String.valueOf(caps.getCapability("platformName")), pool.getPlatformName()),
                "Unexpected platformName: " + caps.getCapability("platformName"));
        Assert.assertFalse(capability(caps, "platformVersion").isEmpty(), "No platformVersion in the session capabilities");
        String udid = udid(driver);
        Assert.assertFalse(udid.isEmpty(), "No udid in the session capabilities");
        pool.getUdid().ifPresent(filter -> Assert.assertTrue(McloudConfig.split(filter).contains(udid),
                "The device of the session is not one of the udid filter of the pool " + pool.getKey()));
        pool.getDeviceName().ifPresent(filter -> Assert.assertTrue(McloudConfig.split(filter).contains(deviceName(driver)),
                "The device of the session is not one of the deviceName filter of the pool " + pool.getKey()));
    }

    /**
     * Ends a session and starts the next one on the same device at once: the grid returns the device of an ended
     * session, so the next session gets it without waiting for the inactivity timeout of the grid.
     */
    protected void assertDeviceReleasedAfterQuit(Capabilities capabilities) {
        WebDriver first = startSession("first", capabilities);
        String udid = udid(first);
        Assert.assertFalse(udid.isEmpty(), "No udid in the session capabilities");
        quitDriver("first");

        MutableCapabilities sameDevice = new MutableCapabilities(capabilities);
        sameDevice.setCapability("appium:udid", udid);
        long start = System.currentTimeMillis();
        WebDriver second = startSession("second", sameDevice);
        long seconds = (System.currentTimeMillis() - start) / 1000;
        Assert.assertEquals(udid(second), udid, "The second session is not on the device of the first one");
        // the grid ends an abandoned session after its inactivity timeout (150 s by default): a device that was not
        // returned on quit would be given only then
        Assert.assertTrue(seconds < 90, "The device of the ended session was given to the next session only after " + seconds + " s");
    }

    /**
     * The tests of real apps and browsers make no sense on a dummy device: skip them with a hint.
     */
    protected static void skipIfDummy(WebDriver driver) {
        if (pure(driver).getPageSource().contains(DUMMY_PACKAGE)) {
            throw new SkipException("The session got a dummy device, which runs no real app: set MCLOUD_ANDROID_REAL_DEVICE_NAME "
                    + "(or MCLOUD_ANDROID_REAL_UDID) to the real devices");
        }
    }

    /**
     * iOS: drags the screen until the element is off the bars at the top and the bottom of the screen (the floating
     * search bar of Settings covers the rows under it, a tap there hits the bar).
     */
    protected static WebElement scrollToMiddle(WebDriver driver, By locator) {
        Dimension window = pure(driver).manage().window().getSize();
        for (int i = 0; i < 5; i++) {
            WebElement element = waitFor(driver).until(ExpectedConditions.presenceOfElementLocated(locator));
            Rectangle rect = element.getRect();
            boolean low = rect.getY() + rect.getHeight() > window.getHeight() * 0.75;
            boolean high = rect.getY() < window.getHeight() * 0.2;
            if (!low && !high) {
                return element;
            }
            executeMobile(driver, "dragFromToForDuration", Map.of("duration", 0.5,
                    "fromX", window.getWidth() / 2, "toX", window.getWidth() / 2,
                    "fromY", window.getHeight() * (low ? 0.6 : 0.4), "toY", window.getHeight() * (low ? 0.4 : 0.6)));
        }
        throw new AssertionError("Cannot scroll " + locator + " to the middle of the screen");
    }

    protected static Object executeMobile(WebDriver driver, String command, Map<String, ?> args) {
        return ((org.openqa.selenium.JavascriptExecutor) pure(driver)).executeScript("mobile: " + command, args);
    }
}
