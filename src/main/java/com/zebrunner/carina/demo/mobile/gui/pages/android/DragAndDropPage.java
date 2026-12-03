package com.zebrunner.carina.demo.mobile.gui.pages.android;

import java.time.Duration;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.FindBy;

import com.zebrunner.carina.utils.mobile.IMobileUtils;
import com.zebrunner.carina.webdriver.decorator.ExtendedWebElement;
import com.zebrunner.carina.webdriver.gui.AbstractPage;

public class DragAndDropPage extends AbstractPage implements IMobileUtils {

    @FindBy(id = "io.appium.android.apis:id/drag_dot_1")
    private ExtendedWebElement target;

    @FindBy(id = "io.appium.android.apis:id/drag_dot_2")
    private ExtendedWebElement rightDestination;

    @FindBy(id = "io.appium.android.apis:id/drag_dot_3")
    private ExtendedWebElement downDestination;

    // "Dropped!" or "No drop" after a drag; drag_text below it has no height, so it is not in the page source
    @FindBy(id = "io.appium.android.apis:id/drag_result_text")
    private ExtendedWebElement dragAndDropMessage;

    public DragAndDropPage(WebDriver driver) {
        super(driver);
    }

    public void dragRight() {
        dragAndDrop(target, rightDestination,Duration.ofSeconds(2),Duration.ofSeconds(3));
    }

    public void dragDown() {
        dragAndDrop(target, downDestination,Duration.ofSeconds(2),Duration.ofSeconds(3));
    }

    public void dragDiagonal() {
        // the hidden dot is visible only while a drag runs: drop on its place, right of dot 3 and under dot 2
        Point from = center(target);
        dragAndDrop(from.getX(), from.getY(), center(rightDestination).getX(), center(downDestination).getY(),
                Duration.ofSeconds(2), Duration.ofSeconds(3));
    }

    private static Point center(ExtendedWebElement element) {
        Point location = element.getLocation();
        Dimension size = element.getSize();
        return new Point(location.getX() + size.getWidth() / 2, location.getY() + size.getHeight() / 2);
    }

    public boolean isDragAndDropMessagePresent(){
        return "Dropped!".equals(dragAndDropMessage.getText());
    }

}
