package com.zebrunner.carina.demo.mcloud;

import java.time.Duration;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import com.zebrunner.agent.core.annotation.TestLabel;
import com.zebrunner.carina.core.registrar.ownership.MethodOwner;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;

/**
 * The device functions of the farm on any Android device, the dummies included: no app, the session starts on the
 * current screen of the device.
 */
public class AndroidDeviceSmokeTest extends AbstractMcloudSmokeTest {
    private static final McloudConfig.Pool POOL = McloudConfig.Pool.ANDROID;

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testSessionReportsDevice() {
        WebDriver driver = startSession("android", androidOptions(POOL));
        assertSessionDevice(driver, POOL);
        Dimension size = pure(driver).manage().window().getSize();
        Assert.assertTrue(size.getWidth() > 0 && size.getHeight() > 0, "Empty window: " + size);
        Map<?, ?> info = (Map<?, ?>) executeMobile(driver, "deviceInfo", Map.of());
        LOGGER.info("Device: {} {}, API {}, locale {}", info.get("manufacturer"), info.get("model"), info.get("apiVersion"), info.get("locale"));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testScreenshotIsPng() {
        WebDriver driver = startSession("android", androidOptions(POOL));
        assertPngScreenshot(driver);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testPageSource() {
        WebDriver driver = startSession("android", androidOptions(POOL));
        String source = pure(driver).getPageSource();
        Assert.assertTrue(StringUtils.contains(source, "<hierarchy"), "The page source is not a UiAutomator2 hierarchy: "
                + StringUtils.abbreviate(source, 200));
        Assert.assertTrue(source.contains("package=\""), "No element with a package in the page source");
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testHomeAndBackKeys() {
        AndroidDriver driver = pure(startSession("android", androidOptions(POOL)));
        driver.pressKey(new KeyEvent(AndroidKey.HOME));
        // a key is injected into the focused window: wait until the launcher has the focus
        String[] last = { "" };
        new WebDriverWait(driver, WAIT, Duration.ofMillis(500)).until(d -> {
            String current = driver.getCurrentPackage();
            boolean settled = StringUtils.isNotBlank(current) && current.equals(last[0]);
            last[0] = current;
            return settled;
        });
        String home = last[0];
        driver.pressKey(new KeyEvent(AndroidKey.BACK));
        Assert.assertTrue(StringUtils.isNotBlank(driver.getPageSource()), "No page source after BACK");
        LOGGER.info("Foreground package after HOME: {}", home);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testAdbShell() {
        WebDriver driver = startSession("android", androidOptions(POOL));
        Object output;
        try {
            output = executeMobile(driver, "shell", Map.of("command", "getprop", "args", new String[] { "ro.build.version.release" }));
        } catch (WebDriverException e) {
            if (StringUtils.containsIgnoreCase(e.getMessage(), "adb_shell")) {
                throw new SkipException("mobile: shell is not allowed on this farm (ADB_SHELL of zebrunner/appium)");
            }
            throw e;
        }
        String release = String.valueOf(output).trim();
        String platformVersion = capability(sessionCapabilities(driver), "platformVersion");
        LOGGER.info("ro.build.version.release: {}, platformVersion: {}", release, platformVersion);
        Assert.assertFalse(release.isEmpty(), "Empty output of getprop");
        Assert.assertTrue(platformVersion.startsWith(release) || release.startsWith(platformVersion),
                "The Android version of the device (" + release + ") is not the platformVersion of the session (" + platformVersion + ")");
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testDeviceReleasedAfterQuit() {
        assertDeviceReleasedAfterQuit(androidOptions(POOL));
    }
}
