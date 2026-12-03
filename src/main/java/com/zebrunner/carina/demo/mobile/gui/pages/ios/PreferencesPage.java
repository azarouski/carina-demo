package com.zebrunner.carina.demo.mobile.gui.pages.ios;

import java.util.Map;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.FindBy;

import com.zebrunner.carina.webdriver.decorator.ExtendedWebElement;
import com.zebrunner.carina.webdriver.decorator.annotations.ClassChain;
import com.zebrunner.carina.webdriver.gui.AbstractPage;

public class PreferencesPage extends AbstractPage {

    @FindBy(xpath = "**/XCUIElementTypeButton[`name == \"com.apple.settings.general\"`]")
    @ClassChain
    private ExtendedWebElement generalButton;
    
    public PreferencesPage(WebDriver driver) {
        super(driver);
    }

    public void clickGeneralBtn() {
        // the floating search bar of Settings covers the rows under it: drag the row up to the middle of the screen
        Dimension window = getDriver().manage().window().getSize();
        if (generalButton.getLocation().getY() > window.getHeight() * 0.6) {
            ((JavascriptExecutor) getDriver()).executeScript("mobile: dragFromToForDuration", Map.of("duration", 0.5,
                    "fromX", window.getWidth() / 2, "toX", window.getWidth() / 2,
                    "fromY", window.getHeight() * 0.6, "toY", window.getHeight() * 0.3));
        }
        generalButton.click();
    }

    public boolean isGeneralBtnPresent() {
        // present, not visible: the row may be under the floating search bar until clickGeneralBtn() drags it up
        return generalButton.isPresent();
    }

    public boolean waitUntilGeneralBtnDisappear() {
        return generalButton.waitUntilElementDisappear(10);
    }

}
