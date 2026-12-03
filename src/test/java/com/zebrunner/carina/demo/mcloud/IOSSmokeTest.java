package com.zebrunner.carina.demo.mcloud;

import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.ScreenOrientation;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.annotations.Test;

import com.zebrunner.agent.core.annotation.TestLabel;
import com.zebrunner.carina.core.registrar.ownership.MethodOwner;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.appmanagement.ApplicationState;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;

/**
 * The functions of the farm on the iOS devices: a real iPhone installs no unsigned app, so the tests use the built-in
 * Settings and Safari.
 */
public class IOSSmokeTest extends AbstractMcloudSmokeTest {
    private static final McloudConfig.Pool POOL = McloudConfig.Pool.IOS;
    private static final String SETTINGS = "com.apple.Preferences";
    private static final By GENERAL = AppiumBy.iOSNsPredicateString("(type == 'XCUIElementTypeButton' OR type == 'XCUIElementTypeCell')"
            + " AND (name == 'com.apple.settings.general' OR label == 'General')");
    private static final By BACK_BUTTON = AppiumBy.iOSClassChain("**/XCUIElementTypeNavigationBar/XCUIElementTypeButton");
    private static final By SEARCH_FIELD = AppiumBy.className("XCUIElementTypeSearchField");

    private XCUITestOptions safariOptions() {
        XCUITestOptions options = iosOptions();
        options.setCapability("browserName", "Safari");
        // the remote debugger of a real device may list Safari after the default 5 s
        options.setCapability("appium:webviewConnectTimeout", 20000);
        return options;
    }

    private XCUITestOptions settingsOptions() {
        XCUITestOptions options = iosOptions();
        options.setBundleId(SETTINGS);
        return options;
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testSessionReportsDevice() {
        WebDriver driver = startSession("ios", iosOptions());
        assertSessionDevice(driver, POOL);
        Dimension size = pure(driver).manage().window().getSize();
        Assert.assertTrue(size.getWidth() > 0 && size.getHeight() > 0, "Empty window: " + size);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testScreenshotIsPng() {
        WebDriver driver = startSession("ios", iosOptions());
        assertPngScreenshot(driver);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testPageSource() {
        WebDriver driver = startSession("settings", settingsOptions());
        String source = pure(driver).getPageSource();
        Assert.assertTrue(StringUtils.contains(source, "XCUIElementTypeApplication"), "The page source is not an XCUITest hierarchy: "
                + StringUtils.abbreviate(source, 200));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testSettingsNavigation() {
        WebDriver driver = pure(startSession("settings", settingsOptions()));
        scrollToMiddle(driver, GENERAL).click();
        waitFor(driver).until(ExpectedConditions.presenceOfElementLocated(BACK_BUTTON));
        waitFor(driver).until(ExpectedConditions.invisibilityOfElementLocated(GENERAL));
        driver.navigate().back();
        waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(GENERAL));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testHomeAndAppSwitch() {
        WebDriver driver = startSession("settings", settingsOptions());
        IOSDriver ios = pure(driver);
        waitFor(driver).until(d -> ios.queryAppState(SETTINGS) == ApplicationState.RUNNING_IN_FOREGROUND);
        executeMobile(driver, "pressButton", Map.of("name", "home"));
        waitFor(driver).until(d -> ios.queryAppState(SETTINGS) != ApplicationState.RUNNING_IN_FOREGROUND);
        ios.activateApp(SETTINGS);
        waitFor(driver).until(d -> ios.queryAppState(SETTINGS) == ApplicationState.RUNNING_IN_FOREGROUND);
        waitFor(driver).until(ExpectedConditions.presenceOfElementLocated(GENERAL));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testKeyboardTyping() {
        WebDriver driver = pure(startSession("settings", settingsOptions()));
        WebElement search = waitFor(driver).until(ExpectedConditions.elementToBeClickable(SEARCH_FIELD));
        search.click();
        search.sendKeys("General");
        waitFor(driver).until(d -> StringUtils.contains(d.findElement(SEARCH_FIELD).getAttribute("value"), "General"));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testSafariOpensWebsite() {
        XCUITestOptions options = safariOptions();
        WebDriver driver = pure(startSession("safari", options));
        driver.get("https://example.com/");
        // only the title: the content of the page changes
        waitFor(driver).until(ExpectedConditions.titleIs("Example Domain"));
        Assert.assertTrue(driver.getCurrentUrl().startsWith("https://example.com"), "Unexpected URL: " + driver.getCurrentUrl());
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testRotation() {
        XCUITestOptions options = safariOptions();
        IOSDriver ios = pure(startSession("safari", options));
        ios.get("https://example.com/");
        try {
            ios.rotate(ScreenOrientation.LANDSCAPE);
            Assert.assertEquals(ios.getOrientation(), ScreenOrientation.LANDSCAPE);
        } finally {
            ios.rotate(ScreenOrientation.PORTRAIT);
        }
        Assert.assertEquals(ios.getOrientation(), ScreenOrientation.PORTRAIT);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testDeviceReleasedAfterQuit() {
        assertDeviceReleasedAfterQuit(iosOptions());
    }
}
