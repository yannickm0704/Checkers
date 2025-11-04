/**
 * 
 */
/**
 * 
 */
module ConnectFour {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires javafx.base;

    opens com.evwn.checkers to javafx.graphics, javafx.fxml;
}