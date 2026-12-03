package com.zebrunner.carina.demo.mcloud;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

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
import com.zebrunner.carina.demo.mobile.gui.pages.common.LoginPageBase;
import com.zebrunner.carina.demo.mobile.gui.pages.common.WelcomePageBase;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.appmanagement.ApplicationState;

/**
 * Real apps on the real Android devices of the farm: the Carina demo app installed by the session and Chrome.
 * The device pool {@code android.real} keeps the dummies of the farm away from these tests.
 */
public class AndroidAppSmokeTest extends AbstractMcloudSmokeTest {
    private static final McloudConfig.Pool POOL = McloudConfig.Pool.ANDROID_REAL;
    /** The Carina demo app, {@code mcloud.android.app} (MCLOUD_ANDROID_APP) for another build. */
    private static final String DEMO_APP = McloudConfig.get("mcloud.android.app")
            .orElse("https://qaprosoft.s3-us-west-2.amazonaws.com/carinademoexample.apk");
    private static final String DEMO_PACKAGE = "com.solvd.carinademoapplication";
    private static final String LOCAL_PAGE_TITLE = "MCloud smoke page";
    private static final String LOCAL_PAGE = "data:text/html;charset=utf-8," + URLEncoder.encode("<!DOCTYPE html><html><head>"
            + "<meta name='viewport' content='width=device-width'><title>" + LOCAL_PAGE_TITLE + "</title></head><body>"
            + "<h1 id='header'>Hello, MCloud</h1><input id='name' type='text'>"
            + "<button id='greet' onclick=\"document.getElementById('out').textContent='Hi, '+document.getElementById('name').value\">Greet</button>"
            + "<p id='out'></p></body></html>", StandardCharsets.UTF_8).replace("+", "%20");

    private UiAutomator2Options demoAppOptions() {
        UiAutomator2Options options = androidOptions(POOL);
        options.setApp(DEMO_APP);
        // the splash screen of the app may be gone before Appium sees it on a fast device
        options.setAppWaitActivity(DEMO_PACKAGE + ".*");
        return options;
    }

    private WelcomePageBase openDemoApp(WebDriver driver) {
        skipIfDummy(driver);
        WelcomePageBase welcomePage = initPage(driver, WelcomePageBase.class);
        Assert.assertTrue(welcomePage.isPageOpened(), "The welcome page of the demo app is not opened");
        return welcomePage;
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testInstallAndLaunchDemoApp() {
        WebDriver driver = startSession("demo-app", demoAppOptions());
        assertSessionDevice(driver, POOL);
        WelcomePageBase welcomePage = openDemoApp(driver);
        Assert.assertEquals(((AndroidDriver) pure(driver)).queryAppState(DEMO_PACKAGE), ApplicationState.RUNNING_IN_FOREGROUND,
                "The demo app is not in the foreground");
        LoginPageBase loginPage = welcomePage.clickNextBtn();
        Assert.assertTrue(loginPage.isPageOpened(), "The login page is not opened after NEXT");
        Assert.assertFalse(loginPage.isLoginBtnActive(), "The login button is enabled before the form is filled");
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testKeyboardTyping() {
        WebDriver driver = startSession("demo-app", demoAppOptions());
        LoginPageBase loginPage = openDemoApp(driver).clickNextBtn();
        loginPage.typeName("MCloud user");
        WebElement name = waitFor(driver).until(ExpectedConditions.presenceOfElementLocated(AppiumBy.id(DEMO_PACKAGE + ":id/name")));
        Assert.assertEquals(name.getText(), "MCloud user", "The typed name");
        loginPage.typePassword("secret");
        loginPage.selectMaleSex();
        loginPage.checkPrivacyPolicyCheckbox();
        Assert.assertTrue(loginPage.isLoginBtnActive(), "The login button is disabled after the form is filled");
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testHomeAndAppSwitch() {
        WebDriver driver = startSession("demo-app", demoAppOptions());
        openDemoApp(driver);
        AndroidDriver android = pure(driver);
        android.pressKey(new KeyEvent(AndroidKey.HOME));
        waitFor(driver).until(d -> android.queryAppState(DEMO_PACKAGE) != ApplicationState.RUNNING_IN_FOREGROUND);
        android.activateApp(DEMO_PACKAGE);
        waitFor(driver).until(d -> android.queryAppState(DEMO_PACKAGE) == ApplicationState.RUNNING_IN_FOREGROUND);
        Assert.assertTrue(initPage(driver, WelcomePageBase.class).isPageOpened(), "The demo app is not back on its welcome page");
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testBackKey() {
        WebDriver driver = startSession("demo-app", demoAppOptions());
        LoginPageBase loginPage = openDemoApp(driver).clickNextBtn();
        Assert.assertTrue(loginPage.isPageOpened(), "The login page is not opened after NEXT");
        AndroidDriver android = pure(driver);
        android.pressKey(new KeyEvent(AndroidKey.BACK));
        // the welcome screen finishes itself after NEXT, so BACK of the login screen leaves the app
        waitFor(driver).until(d -> android.queryAppState(DEMO_PACKAGE) != ApplicationState.RUNNING_IN_FOREGROUND);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testRotation() {
        WebDriver driver = startSession("demo-app", demoAppOptions());
        openDemoApp(driver);
        AndroidDriver android = pure(driver);
        try {
            android.rotate(ScreenOrientation.LANDSCAPE);
            Assert.assertEquals(android.getOrientation(), ScreenOrientation.LANDSCAPE);
            Dimension landscape = android.manage().window().getSize();
            Assert.assertTrue(landscape.getWidth() > landscape.getHeight(), "The window is not landscape: " + landscape);
        } finally {
            android.rotate(ScreenOrientation.PORTRAIT);
        }
        Assert.assertEquals(android.getOrientation(), ScreenOrientation.PORTRAIT);
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testChromeLocalPage() {
        UiAutomator2Options options = androidOptions(POOL);
        options.setCapability("browserName", "Chrome");
        WebDriver driver = pure(startSession("chrome", options));
        driver.get(LOCAL_PAGE);
        waitFor(driver).until(ExpectedConditions.titleIs(LOCAL_PAGE_TITLE));
        Assert.assertEquals(driver.findElement(By.id("header")).getText(), "Hello, MCloud");
        driver.findElement(By.id("name")).sendKeys("Carina");
        driver.findElement(By.id("greet")).click();
        waitFor(driver).until(ExpectedConditions.textToBe(By.id("out"), "Hi, Carina"));
    }

    @Test
    @MethodOwner(owner = "qpsdemo")
    @TestLabel(name = "feature", value = { "mobile", "mcloud", "smoke" })
    public void testChromeOpensWebsite() {
        UiAutomator2Options options = androidOptions(POOL);
        options.setCapability("browserName", "Chrome");
        WebDriver driver = pure(startSession("chrome", options));
        driver.get("https://example.com/");
        // only the title: the content of the page changes
        waitFor(driver).until(ExpectedConditions.titleIs("Example Domain"));
        Assert.assertTrue(driver.getCurrentUrl().startsWith("https://example.com"), "Unexpected URL: " + driver.getCurrentUrl());
    }
}
