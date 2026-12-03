package com.zebrunner.carina.demo.mobile.gui.pages.android;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.zebrunner.carina.demo.mobile.gui.pages.common.ContactUsPageBase;
import com.zebrunner.carina.demo.mobile.gui.pages.common.WebViewPageBase;
import org.openqa.selenium.WebDriver;

import com.zebrunner.carina.utils.factory.DeviceType;

@DeviceType(pageType = DeviceType.Type.ANDROID_PHONE, parentClass = WebViewPageBase.class)
public class WebViewPage extends WebViewPageBase {

    /**
     * The site the web view of the demo app opens is gone (a parked domain now), so the web view opens a local contact
     * form instead: no network, no real form submitted.
     */
    private static final String CONTACT_US_PAGE = "data:text/html;charset=utf-8," + URLEncoder.encode("<!DOCTYPE html><html><head>"
            + "<meta name='viewport' content='width=device-width'><title>Contact us</title></head><body>"
            + "<form onsubmit=\"event.preventDefault();document.getElementById('done').style.display='block';\">"
            + "<input name='Name' type='text' placeholder='Name'><input name='Email' type='email' placeholder='Email'>"
            + "<textarea name='Textarea' placeholder='Question'></textarea><button type='submit'>Send</button></form>"
            + "<div id='done' style='display:none'>Thank you for subscribing!</div></body></html>", StandardCharsets.UTF_8)
            .replace("+", "%20");

    public WebViewPage(WebDriver driver) {
        super(driver);
    }

    @Override
    public ContactUsPageBase goToContactUsPage() {
        getDriver().get(CONTACT_US_PAGE);
        return initPage(getDriver(), ContactUsPageBase.class);
    }

}
