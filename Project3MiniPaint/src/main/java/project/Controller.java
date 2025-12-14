package project;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.ImageCursor;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Slider;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;

/**
 * @author Thomas Bolinger - bolitj01
 */

/*
* Andrew:
*   Line
*   Delete Shapes
* 
* Caitlyn:
*   Text
*   Ellipse
*   Text Editing
*
* Alex:
*   Rectangle
*   Flickering
* */

public class Controller {
	/**
	 * These Rectangle's function as the menu icon borders that get outlined in the menu ribbon
	 */
	@FXML
	private Rectangle circleMenuBorder;
	@FXML
	private Rectangle lineMenuBorder;
	@FXML
	private Rectangle rectangleMenuBorder;
	@FXML
	private Rectangle textMenuBorder;
	@FXML
	private Rectangle selectMenuBorder;
	@FXML
	private Rectangle animateMenuBorder;
	/**
	 * All the menu borders together to do checks 
	 * for avoiding animating them, etc.
	 */
	private List<Rectangle> menuBorders;

	/**
	 * Menu icon shapes that are colored by the sliders
	 */
	@FXML
	private Line menuLine;
	@FXML
	private Rectangle menuRectangle;
	@FXML
	private Circle menuCircle;
	@FXML
	private Text menuText;

	@FXML
	private CheckBox filledChk;

	@FXML
	private Slider redSlider;
	@FXML
	private Slider greenSlider;
	@FXML
	private Slider blueSlider;
	
	/**
	 * The drawing space in the center of the application
	 */
	@FXML 
	private Pane pane;

	//Cursor for interaction modes
	ImageCursor drawCursor;

	//The color that is determined by the combination of color Slider values
	private Color selectedColor;
	
	/**
	 * The node that is currently selected. It will have a border around it
	 * set by the select() method;
	 */
	private Node selectedNode;
	
	/**
	 * Mode can be any of the following:
	 * line: create a Line
	 * rectangle: create a Rectangle
	 * circle: create a Circle
	 * text: create a Text
	 * select: select any existing node
	 * animate: add animation to any selected node
	 */
	private String mode;
	
	//Flag to know if we are currently drawing a new shape (creating or resizing)
	private boolean drawing = false;

	//Store all shape animations
	ParallelTransition shapeTransitions;
	//Keep track of the transition currently being made
	TranslateTransition currentTransition;
	//Flicker the selectedNode to indicate that is the one being animated
	FadeTransition animationFader;

	//********* Extra credit variables
	//Distance from mouse in X and Y
	private double dX;
	private double dY;
	//********* End of extra credit

	@FXML
	void initialize() {
		//Put all menu borders together to check them with .contains later
		menuBorders = List.of(circleMenuBorder, lineMenuBorder,
				rectangleMenuBorder, textMenuBorder,
				selectMenuBorder, animateMenuBorder);

		//Avoid getting stuck on the checkbox when pressing spacebar
		filledChk.setFocusTraversable(false);


		//Put the same colorChange event on all sliders
		Slider[] sliders = {redSlider, greenSlider, blueSlider};
		for (Slider slider: sliders) {
            slider.valueProperty().addListener(e->colorChange());
		}

		//Initial slider colors
		redSlider.adjustValue(123);
		greenSlider.adjustValue(198);
		blueSlider.adjustValue(248);

		//Initialize image cursors for draw cursor
		/*
		 * The numbers shift the image a bit to put the tip of the pencil
		 * right where the mouse will actually click (called a cursor hot spot)
		 */
		Image drawImg = new Image(getClass().getResourceAsStream("draw-cursor.png"), -70, -70, true, true);
		drawCursor = new ImageCursor(drawImg, 70, 70);

		//Holds all other shape transitions
		shapeTransitions = new ParallelTransition();

		//Add all MousePress pane events (SceneBuilder can only assign one)
		pane.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
			createShape(e);
		});
		pane.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
			animateShape(e);
		});
	}

	/**
	 * When the color Slider's values change,
	 * Set the color of selectedColor and
	 * change the color of the menu icon shapes
	 * to match. 
	 */
	void colorChange() {
        selectedColor = Color.rgb((int) redSlider.getValue(), (int) greenSlider.getValue(),
                (int) blueSlider.getValue());
        menuLine.setStroke(selectedColor);
        menuText.setFill(selectedColor);
        menuCircle.setFill(selectedColor);
        menuRectangle.setFill(selectedColor);
	}
	
	/**
	 * MousePress on the StackPane containing circleMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void circleMode() {
		mode = "circle";
		pane.setCursor(drawCursor);
		select(circleMenuBorder);
	}

	/**
	 * MousePress on the StackPane containing lineMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void lineMode() {
		mode = "line";
		pane.setCursor(drawCursor);
		select(lineMenuBorder);
	}

	/**
	 * MousePress on the StackPane containing rectangleMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void rectangleMode() {
		mode = "rectangle";
		pane.setCursor(drawCursor);
		select(rectangleMenuBorder);
	}

	/**
	 * MousePress on the StackPane containing textMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void textMode() {
		mode = "text";
		pane.setCursor(drawCursor);
		select(textMenuBorder);
	}

	/**
	 * MousePress on the StackPane containing selectMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void selectMode() {
        /*
        * If you animate a shape and get it to flicker, and then hit the select menu button,
        * you essentially skip the part of the animation logic which stops the flicker animation,
        * this check has been added to stop a shape from flickering in such a scenario
        * */
        if(animationFader != null && animationFader.getStatus().equals(Animation.Status.RUNNING)){
            animationFader.jumpTo(Duration.ZERO);
            animationFader.stop();
        }

		mode = "select";
		pane.setCursor(null); //Cursor back to normal
		select(selectMenuBorder);
	}

	/**
	 * MousePress event on the StackPane containing animateMenuBorder
	 * Assigned in the FXML
	 */
	@FXML
	void animateMode() {
		mode = "animate";
		//Avoid null point and animating any menu borders
		if (selectedNode != null && !menuBorders.contains(selectedNode)) {
			/*
			 * Flicker the selectedNode
			 * Flicker duration is 1 second and repeats indefinitely until turned off
			 */

            // what if animate is already playing? stop the animation
            if(animationFader != null && animationFader.getStatus().equals(Animation.Status.RUNNING)){
                animationFader.jumpTo(Duration.ZERO);
                animationFader.stop();
            }

            animationFader = new FadeTransition(Duration.seconds(1.0), selectedNode);
            animationFader.setCycleCount(Animation.INDEFINITE);
            animationFader.setFromValue(1.0);
            animationFader.setToValue(0.0);
            animationFader.setAutoReverse(true);
            animationFader.play();

            /*
			 * Initialize the currentTransition to the selectedNode
			 * Animation duration is 1 second
			 */
            currentTransition = new TranslateTransition(Duration.seconds(1), selectedNode);
			//No need to set the fromX or FromY as it will be the current node's X and Y by default
		}
	}

	/**
	 * KeyPress event on the entire application
	 * Assigned in the FXML
	 */
	@FXML
	void globalKeyEvents(KeyEvent e) {
        //ESCAPE: Deselect shape or draw mode by returning to selectMode
        if (e.getCode().equals(KeyCode.ESCAPE)) {
            // Reset and stop translation animations
            if (shapeTransitions.getStatus() == Animation.Status.RUNNING) {
                shapeTransitions.jumpTo(Duration.ZERO);
                shapeTransitions.stop();
            }
            // Reset and stop flickering animations
            if(animationFader != null && animationFader.getStatus().equals(Animation.Status.RUNNING)){
                animationFader.jumpTo(Duration.ZERO);
                animationFader.stop();
            }
            selectMode();
        }
		//Change text on a text
        if (selectedNode instanceof Text text){
            //DELETE or BACK_SPACE: Remove last character of Text
            //Any other key: Add character to Text
            StringBuilder str = new StringBuilder(text.getText());
            if (e.getCode()==(KeyCode.DELETE)||e.getCode()==(KeyCode.BACK_SPACE)){
                if (str.isEmpty()){
                    return;
                }
                else str.deleteCharAt(str.length()-1);
            }
            else{
                str.append(e.isShiftDown() ? e.getText().toUpperCase() : e.getText()); //only typing in upper rn
            }
            text.setText(str.toString());
        }
		//DELETE or BACK_SPACE: Delete shape
		else if (e.getCode().equals((KeyCode.DELETE))||e.getCode().equals(KeyCode.BACK_SPACE)) {
            // Remove shapes translation animations
            for(int transitionIndex = 0; transitionIndex < shapeTransitions.getChildren().size(); transitionIndex++){
                if(shapeTransitions.getChildren().get(transitionIndex) instanceof TranslateTransition translation){
                    if(translation.getNode().equals(selectedNode)){
                        shapeTransitions.getChildren().remove(transitionIndex);
                        transitionIndex--;
                    }
                }
            }
            pane.getChildren().remove(selectedNode);
            selectMode();
		}
		//SPACE: Reset and play animations
        else if (e.getText().equals(" ")) {
            shapeTransitions.playFromStart();
        }
	}

	/**
	 * MousePress event to create a shape on the drawing space
	 */
	void createShape(MouseEvent e) {
		//Avoid null pointer
		if (selectedNode == null) {
			return;
		}

		//select and animate mode do not allow drawing a shape
		if (!(mode.equals("select") || mode.equals("animate"))) {
			//Get mouse coordinates
			//TODO
            double x = e.getX();
            double y = e.getY();

			//Set up the new Shape
			final Shape newShape;

			//Make the correct kind of shape based on the mode
            //Make the correct kind of shape based on the mode
            if(mode.equals("line")){
                Line line = new Line(x, y, x, y);
                line.setStrokeWidth(5);
                newShape = line;
            }
            else if (mode.equals("text")){
                newShape = new Text (x,y,"TEXT");
            }
            else if (mode.equals("circle")){
                newShape = new Ellipse(x,y,20,20);
            } else if (mode.equals("rectangle")){
               // TODO Alex's part
                newShape = new Rectangle(x, y, 0, 0);
            } else { // Never used but IDE yells at you if not included!! :(
                newShape = null;
            }

            if(filledChk.isSelected() && !(newShape instanceof Line)){
                newShape.setFill(selectedColor);
                newShape.setStroke(Color.TRANSPARENT);
            } else{
                newShape.setFill(Color.TRANSPARENT);
                newShape.setStroke(selectedColor);
            }

            pane.getChildren().add(newShape);

			//Add Mouse Press to select the shape
            newShape.addEventHandler(MouseEvent.MOUSE_PRESSED, e2 -> {
				//Don't select the shape if we are drawing a new one
				if (!drawing) {
                    select(newShape);

                    if(mode != null && mode.equals("select")){ // We don't want to change variables used for manipulation of selected objects when we are not trying to select an object
                        // This is used to set up the offsets to meet extra credit requirements by removing jumping when moving
                        dX = 0;
                        dY = 0;
                        double mouseX = e2.getX(), mouseY = e2.getY();
                        if (selectedNode instanceof Line line) { // This isn't useful for moving the line but the dX/dY help in animating the line
                            // Get the difference from the middle of the line in the x-direction and the mouse's x position
                            dX = (line.getStartX() + line.getEndX()) / 2 - mouseX;
                            // Get the difference from the middle of the line in the y-direction and the mouse's Y position
                            dY = (line.getStartY() + line.getEndY()) / 2 - mouseY;
                        } else if (selectedNode instanceof Text text) {
                            // Get the difference from the text's position in the x-direction and the mouse's x position (same math is done for the ellipse and rectangle)
                            dX = text.getX() - mouseX;
                            // Get the difference from the text's position in the y-direction and the mouse's y position (same math is done for the ellipse and rectangle)
                            dY = text.getY() - mouseY;
                        } else if (selectedNode instanceof Ellipse ellipse) {
                            dX = ellipse.getCenterX() - mouseX;
                            dY = ellipse.getCenterY() - mouseY;
                        } else if (selectedNode instanceof Rectangle rectangle) {
                            dX = rectangle.getX() - mouseX;
                            dY = rectangle.getY() - mouseY;
                        }
				    }
                }
			});
			
			//Add Mouse Drag to move the shape
			newShape.setOnMouseDragged(e2 -> {
				//TODO
                moveShape(e2);
			});		
			drawing = true;
		}

	}

	@FXML
	/**
	 * MouseDrag event to size a shape after pressing to create the shape
	 * @param e
	 */
	void resizeShape(MouseEvent e) {
		//Avoid null pointer
		if (selectedNode == null) {
			return;
		}

		//Mouse coordinates
		//TODO
        double x = e.getX();
        double y = e.getY();

		//Are we still drawing a new shape?
		if (drawing) {

			//The last added shape is the one to change
			Shape lastShape = (Shape)pane.getChildren().get(pane.getChildren().size() - 1);

			//Update the shape based on what kind of shape it is
			//TODO
            if(lastShape instanceof Line line){
                line.setEndX(x);
                line.setEndY(y);
            } else if (lastShape instanceof Text text){
                text.setFont(new Font(Math.abs(y-text.getY())));
            }
            else if (lastShape instanceof Ellipse ellipse){
                ellipse.setRadiusX((Math.abs(ellipse.getCenterX()-x)));
                ellipse.setRadiusY((Math.abs(ellipse.getCenterY()-y)));
            }else if(lastShape instanceof Rectangle rectangle){
                //TODO
                double rectX = Math.abs(rectangle.getX() - x);
                double rectY = Math.abs(rectangle.getY() - y);
                rectangle.setWidth(rectX);
                rectangle.setHeight(rectY);
            }

		}
	}

	@FXML
	/**
	 * MouseReleased event when the mouse is released after creating/resizing the 
	 * inserted shape.
	 * Should revert to select mode automatically
	 */
	void doneDrawing(MouseEvent e) {
		//If it is select or animate mode, we want to allow selecting shapes
		if (mode != null && !(mode.equals("select") || mode.equals("animate"))) {
			drawing = false;
			//Back to select mode
			selectMode();
			//Select the last created node
			select(pane.getChildren().get(pane.getChildren().size() - 1));
		}
	}

	@FXML
	/**
	 * MouseDrag event added to a created shape.
	 * When the shape is dragged, it moves with the mouse
	 */
	void moveShape(MouseEvent e) {
		//Don't move shapes when we are drawing a new one 
		if (!drawing) {
			// Check event source for shape type
			Object source = e.getSource();
			//Get mouse coordinates
			//TODO
            double x = e.getX() + dX;
            double y = e.getY() + dY;
			
			//Move the shape based on what kind of shape it is
			//TODO
            if(source instanceof Line line){
                // Due to the unique nature of lines and their movement, we actually don't want them to have the offset applied to the mouse coords (so we undo that)
                x -= dX;
                y -= dY;
                double distFromStart = Math.sqrt(Math.pow(line.getStartX() - x, 2) + Math.pow(line.getStartY() - y, 2));
                double distFromEnd = Math.sqrt(Math.pow(line.getEndX() - x, 2) + Math.pow(line.getEndY() - y, 2));
                if(distFromEnd > distFromStart){
                    line.setStartX(x);
                    line.setStartY(y);
                }else{
                    line.setEndX(x);
                    line.setEndY(y);
                }
            } else if (source instanceof Text text){
                text.setX(x);
                text.setY(y);
            }
            else if (source instanceof Ellipse ellipse){
                ellipse.setCenterX(x);
                ellipse.setCenterY(y);
            }else if (source instanceof Rectangle rectangle){
                rectangle.setX(x);
                rectangle.setY(y);
            }
		}
	}

	/**
	 * MousePress on the pane - Sets the animation destination 
	 * for the currently selected shape.
	 * Adds the animation to shapeAnimations.
	 */
	@FXML
	void animateShape(MouseEvent e) {
		//Avoid animating menu borders
		if (mode != null && mode.equals("animate") && !menuBorders.contains(selectedNode)) {
			/*
			 * If animate mode is set, we know the currentTransition
			 * is ready to be finalized to where we are clicking now
			 */
			//Finalize the currentTransition depending on the shape
			//TODO
            double x = e.getX() + dX;
            double y = e.getY() + dY;

            //System.out.println("Added animation"); //For debugging

            currentTransition.setFromX(0);
            currentTransition.setFromY(0);
            if(selectedNode instanceof Line line){
                currentTransition.setByX(x - (line.getStartX()+line.getEndX())/2);
                currentTransition.setByY(y - (line.getStartY()+line.getEndY())/2);
            } else if (selectedNode instanceof Text text){
                currentTransition.setByX(x - text.getX());
                currentTransition.setByY(y - text.getY());
            } else if (selectedNode instanceof Ellipse ellipse){
                currentTransition.setByX(x - ellipse.getCenterX());
                currentTransition.setByY(y - ellipse.getCenterY());
            }else if(selectedNode instanceof Rectangle rectangle){ //TODO Alex
                currentTransition.setByX(x - rectangle.getX()); // move horizontally
                currentTransition.setByY(y - rectangle.getY());  // move vertically
            }

            //Add the animation to shapeTransitions
            //TODO
            shapeTransitions.getChildren().add(currentTransition);

			//Finish flickering since the animation is set
			//TODO Alex
            // stop fade animation
            animationFader.jumpTo(Duration.ZERO);
            animationFader.stop();

			//Go back to select mode
			selectMode();
		}
	}

	/**
	 * "Select" a given Node. This will deselect
	 * any Node that is currently selected, and
	 * add a border around the new Node.
	 * @param n
	 */
	void select(Node n) {
		deselect();
		selectedNode = n;
		addBorder(n);
	}

	/**
	 * "Deselect" the Node that is currently selected. 
	 * Takes off the selection border.
	 * selectedNode is nullified;
	 */
	void deselect() {
		removeBorder(selectedNode);
		selectedNode = null;
	}

	/**
	 * Puts a border around a Node by giving it the
	 * style class "selected" which is styled in
	 * style.css
	 * @param n the Node to put a border on
	 */
	void addBorder(Node n) {
		try {
			n.getStyleClass().add("selected");
		} catch (Exception e) {
			//Ignore when no node is selected
		}
	}

	/**
	 * Removes a border from a Node by removing the
	 * style class "selected" which is styled in
	 * style.css
	 * @param n the Node to remove a border from
	 */
	void removeBorder(Node n) {
		try {
			n.getStyleClass().remove("selected");
		} catch (NullPointerException e) {
			/*
			 * This will happen if no node is selected.
			 * In this case that is OK and expected.
			 */
		}
	}
}