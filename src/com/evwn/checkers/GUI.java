package com.evwn.checkers;

import javafx.animation.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.List;
import java.util.Random;

public class GUI extends Application {

    private Board board;
    private AIPlayer ai1; // for human vs ai (ai1) or ai vs ai (ai1)
    private AIPlayer ai2; // second ai for ai vs ai
    private AIPlayer.Difficulty selectedDifficulty = AIPlayer.Difficulty.FAIR;
    private AIPlayer.Difficulty selectedDifficulty2 = AIPlayer.Difficulty.FAIR;

    private boolean humanTurn; // true -> red (r) moves; we use 'r' as human default
    private boolean playWithAI=false;
    private boolean aiVsAi=false;
    private boolean aiThinking=false;

    private GridPane boardGrid;
    private Pane animationPane;
    private Text statusText;
    private Button[] colButtons; // not used for checkers but keep for compatibility
    private final double S = 64; // tile size
    private Circle[][] pieceViews = new Circle[8][8];

    @Override
    public void start(Stage primaryStage) {
        showStartMenu(primaryStage);
    }

    private void showStartMenu(Stage stage) {
        VBox menu = new VBox(14);
        menu.setPadding(new Insets(20));
        menu.setAlignment(Pos.CENTER_LEFT);

        Text title = new Text("Checkers / Draughts AI");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Button hvh = new Button("Human vs Human");
        Button hvai = new Button("Human vs AI");
        Button aivai = new Button("AI vs AI");

        hvh.setOnAction(e -> { playWithAI=false; aiVsAi=false; startGame(stage); });
        hvai.setOnAction(e -> { playWithAI=true; aiVsAi=false; showDifficultyMenu(stage,false); });
        aivai.setOnAction(e -> { playWithAI=true; aiVsAi=true; showDifficultyMenu(stage,true); });

        menu.getChildren().addAll(title, hvh, hvai, aivai);
        stage.setScene(new Scene(menu, 360, 220));
        stage.setTitle("Checkers AI - Menu");
        stage.show();
    }

    private void showDifficultyMenu(Stage stage, boolean aiVsAi) {
        VBox menu = new VBox(12);
        menu.setPadding(new Insets(20));
        menu.setAlignment(Pos.CENTER_LEFT);
        Text t = new Text(aiVsAi ? "Select AI 1 difficulty" : "Select AI difficulty");
        Button easy = new Button("Easy");
        Button fair = new Button("Fair");
        Button hard = new Button("Hard");
        easy.setOnAction(e -> { selectedDifficulty = AIPlayer.Difficulty.EASY; if (aiVsAi) showDifficultyMenu2(stage); else startGame(stage); });
        fair.setOnAction(e -> { selectedDifficulty = AIPlayer.Difficulty.FAIR; if (aiVsAi) showDifficultyMenu2(stage); else startGame(stage); });
        hard.setOnAction(e -> { selectedDifficulty = AIPlayer.Difficulty.HARD; if (aiVsAi) showDifficultyMenu2(stage); else startGame(stage); });

        menu.getChildren().addAll(t, easy, fair, hard);
        stage.setScene(new Scene(menu, 320, 220));
        stage.setTitle("Select Difficulty");
        stage.show();
    }

    private void showDifficultyMenu2(Stage stage) {
        VBox menu = new VBox(12);
        menu.setPadding(new Insets(20));
        menu.setAlignment(Pos.CENTER_LEFT);
        Text t = new Text("Select AI 2 difficulty");
        Button easy = new Button("Easy");
        Button fair = new Button("Fair");
        Button hard = new Button("Hard");
        easy.setOnAction(e -> { selectedDifficulty2 = AIPlayer.Difficulty.EASY; startGame(stage); });
        fair.setOnAction(e -> { selectedDifficulty2 = AIPlayer.Difficulty.FAIR; startGame(stage); });
        hard.setOnAction(e -> { selectedDifficulty2 = AIPlayer.Difficulty.HARD; startGame(stage); });

        menu.getChildren().addAll(t, easy, fair, hard);
        stage.setScene(new Scene(menu, 320, 220));
        stage.setTitle("Select Difficulty 2");
        stage.show();
    }

    private void startGame(Stage stage) {
        board = new Board();
        humanTurn = true; // red starts
        aiThinking = false;
        animationPane = new Pane();
        animationPane.setPrefSize(8*S,8*S);
        animationPane.setMouseTransparent(true);

        if (playWithAI) {
            ai1 = new AIPlayer('b', selectedDifficulty); // AI controlling black by default (opponent)
            if (aiVsAi) ai2 = new AIPlayer('r', selectedDifficulty2); // second AI plays red
        } else {
            ai1 = null; ai2 = null;
        }

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(8));

        // top controls
        HBox top = new HBox(10);
        Button restart = new Button("Restart");
        Button back = new Button("Menu");
        restart.setOnAction(e -> startGame(stage));
        back.setOnAction(e -> showStartMenu(stage));
        statusText = new Text("Red (r) to move");
        top.getChildren().addAll(restart, back, statusText);

        // board grid
        boardGrid = new GridPane();
        boardGrid.setGridLinesVisible(false);
        boardGrid.setPrefSize(8*S,8*S);
        boardGrid.setMaxSize(8*S,8*S);

        for (int r=0;r<8;r++){
            for (int c=0;c<8;c++){
                Rectangle rect = new Rectangle(S,S);
                if ((r+c)%2==0) rect.setFill(Color.BEIGE);
                else rect.setFill(Color.SADDLEBROWN);
                StackPane cell = new StackPane(rect);
                final int rr=r, cc=c;
                cell.setOnMouseClicked(ev -> {
                    // ignore clicks when AI vs AI or ai is thinking
                    if (aiVsAi || aiThinking) return;
                    if (ev.getButton()!= MouseButton.PRIMARY) return;
                    onCellClicked(rr,cc);
                });
                boardGrid.add(cell,c,r);
            }
        }

        // pieceViews and initial draw
        for (int r=0;r<8;r++){
            for (int c=0;c<8;c++){
                Circle ch = new Circle(S*0.4);
                ch.setVisible(false);
                pieceViews[r][c]=ch;
                StackPane cell = (StackPane)getNodeByRowColumnColumn(boardGrid,r,c);
                cell.getChildren().add(ch);
            }
        }
        updateBoardView();

        StackPane boardStack = new StackPane(boardGrid, animationPane);
        root.setTop(top);
        root.setCenter(boardStack);

        stage.setScene(new Scene(root));
        stage.setTitle("Checkers AI");
        stage.sizeToScene();
        stage.show();

        // if AI vs AI, start loop
        if (playWithAI && aiVsAi) {
            disableBoard(true);
            runAIVsAI();
        } else {
            disableBoard(false);
        }
    }

    // keep track of selected piece and legal moves
    private int selR=-1, selC=-1;
    private List<Move> legalMovesForSelected = null;

    private void onCellClicked(int r, int c){
        char piece = board.get(r,c);
        if (selR==-1){ // choose piece
            if (piece==' ' ) return;
            // only allow selecting side whose turn it is: red -> 'r'/'R', black -> 'b'/'B'
            char side = humanTurn ? 'r' : 'b';
            if (Character.toLowerCase(piece)!=side) return;
            selR=r; selC=c;
            // compute legal moves from this piece
            legalMovesForSelected = board.getAllLegalMoves(side).stream().filter(m->{
                int[] f = m.from(), t = m.to();
                return f[0]==r && f[1]==c;
            }).toList();
            highlightLegal(legalMovesForSelected);
        } else {
            // if same clicked, deselect
            if (selR==r && selC==c) { clearHighlights(); selR=-1; selC=-1; legalMovesForSelected=null; return; }
            // check if there is a legal move to that cell
            if (legalMovesForSelected!=null) {
                Move chosen = null;
                for (Move m : legalMovesForSelected){
                    int[] to = m.to();
                    if (to[0]==r && to[1]==c) { chosen=m; break; }
                }
                if (chosen!=null){
                    doPlayerMove(chosen);
                }
            }
            clearHighlights();
            selR=-1; selC=-1; legalMovesForSelected=null;
        }
    }

    private void highlightLegal(List<Move> moves){
        // simple highlight by tinting background rectangles
        clearHighlights();
        for (Move m : moves){
            int[] to = m.to();
            StackPane cell = (StackPane)getNodeByRowColumnColumn(boardGrid,to[0],to[1]);
            Rectangle r = (Rectangle)cell.getChildren().get(0);
            r.setStrokeWidth(3);
            r.setStroke(Color.GOLD);
        }
    }

    private void clearHighlights(){
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            StackPane cell = (StackPane)getNodeByRowColumnColumn(boardGrid,r,c);
            Rectangle rect = (Rectangle)cell.getChildren().get(0);
            rect.setStrokeWidth(0);
        }
    }

    private void doPlayerMove(Move m){
        if (aiThinking) return;
        disableBoard(true);
        // animate then apply
        int[] from = m.from();
        int[] to = m.to();

        Circle view = pieceViews[from[0]][from[1]];
        double startX = view.localToScene(0,0).getX();
        // we'll animate using translation relative to animationPane
        Circle anim = new Circle(view.getRadius(), (Color)view.getFill());
        anim.setTranslateX(from[1]*S + S/2);
        anim.setTranslateY(from[0]*S + S/2);
        animationPane.getChildren().add(anim);

        TranslateTransition tt = new TranslateTransition(Duration.seconds(0.35), anim);
        tt.setToX(to[1]*S + S/2);
        tt.setToY(to[0]*S + S/2);
        tt.setInterpolator(Interpolator.EASE_IN);

        tt.setOnFinished(e -> {
            animationPane.getChildren().remove(anim);
            board.makeMove(m);
            updateBoardView();
            // check terminal
            if (board.isTerminal()){
                char w = board.getWinner();
                if (w=='r') statusText.setText("Red (r) wins!");
                else if (w=='b') statusText.setText("Black (b) wins!");
                else statusText.setText("Draw!");
                disableBoard(true);
                return;
            }
            // switch turn
            humanTurn = !humanTurn;
            statusText.setText(humanTurn ? "Red (r) to move" : "Black (b) to move");
            disableBoard(false);
            // if playing with AI and it's AI turn, trigger AI
            if (playWithAI && !humanTurn && !aiVsAi) {
                runAISingleMove();
            }
        });
        tt.play();
    }

    private void runAISingleMove(){
        aiThinking=true;
        disableBoard(true);
        statusText.setText("AI thinking...");
        new Thread(() -> {
            try { Thread.sleep(800 + new Random().nextInt(1200)); } catch (InterruptedException ignored){}
            Move m = ai1.chooseMove(board);
            if (m==null) {
                Platform.runLater(() -> {
                    statusText.setText("AI has no moves. Game over.");
                    disableBoard(true);
                    aiThinking=false;
                });
                return;
            }
            Platform.runLater(() -> {
                // animate and apply
                animateAndApplyMove(m, () -> {
                    aiThinking=false;
                    if (board.isTerminal()){
                        char w = board.getWinner();
                        if (w=='r') statusText.setText("Red (r) wins!");
                        else if (w=='b') statusText.setText("Black (b) wins!");
                        else statusText.setText("Draw!");
                        disableBoard(true);
                    } else {
                        humanTurn = !humanTurn;
                        statusText.setText(humanTurn ? "Red (r) to move" : "Black (b) to move");
                        disableBoard(false);
                    }
                });
            });
        }).start();
    }

    private void runAIVsAI(){
        // both ai1 and ai2 are not null. We'll run on new thread, alternating turns, but use Platform.runLater for GUI calls.
        new Thread(() -> {
            AIPlayer current = ai2; // we constructed ai2 as red earlier
            while (!board.isTerminal()){
                AIPlayer aiForMove = current;
                Platform.runLater(() -> statusText.setText((aiForMove.getDisc()=='r' ? "AI (red)" : "AI (black)") + " thinking..."));
                try { Thread.sleep(800 + new Random().nextInt(1000)); } catch (InterruptedException ignored){}
                Move m = aiForMove.chooseMove(board);
                if (m==null) break;
                // apply on UI thread
                Object lock = new Object();
                Platform.runLater(() -> animateAndApplyMove(m, () -> {
                    // nothing extra here
                }));
                try { Thread.sleep(1100); } catch (InterruptedException ignored){}
                current = (current==ai1)? ai2 : ai1;
            }
            Platform.runLater(() -> {
                if (board.isTerminal()){
                    char w = board.getWinner();
                    if (w=='r') statusText.setText("Red AI wins!");
                    else if (w=='b') statusText.setText("Black AI wins!");
                    else statusText.setText("Draw!");
                }
                disableBoard(true);
            });
        }).start();
    }

    private void animateAndApplyMove(Move m, Runnable finished) {
        int[] from = m.from();
        int[] to = m.to();
        Circle view = pieceViews[from[0]][from[1]];
        Color color = (Color)view.getFill();
        Circle anim = new Circle(view.getRadius(), color);
        anim.setTranslateX(from[1]*S + S/2);
        anim.setTranslateY(from[0]*S + S/2);
        animationPane.getChildren().add(anim);

        TranslateTransition tt = new TranslateTransition(Duration.seconds(0.35), anim);
        tt.setToX(to[1]*S + S/2);
        tt.setToY(to[0]*S + S/2);
        tt.setInterpolator(Interpolator.EASE_IN);
        tt.setOnFinished(e -> {
            animationPane.getChildren().remove(anim);
            board.makeMove(m);
            updateBoardView();
            finished.run();
        });
        tt.play();
    }

    private void updateBoardView(){
        for (int r=0;r<8;r++){
            for (int c=0;c<8;c++){
                char p = board.get(r,c);
                Circle ch = pieceViews[r][c];
                if (p==' '){
                    ch.setVisible(false);
                } else {
                    ch.setVisible(true);
                    if (p=='r' || p=='R') ch.setFill(Color.RED);
                    else ch.setFill(Color.BLACK);
                    // kings representation: stroke
                    if (p=='R' || p=='B') ch.setStroke(Color.GOLD);
                    else ch.setStroke(null);
                }
            }
        }
    }

    private void disableBoard(boolean disable){
        // we prevent selection by relying on flag aiThinking and check in handlers
        aiThinking = disable;
    }

    private javafx.scene.Node getNodeByRowColumnColumn(GridPane grid, int row, int column){
        for (javafx.scene.Node node: grid.getChildren()){
            Integer r = GridPane.getRowIndex(node);
            Integer c = GridPane.getColumnIndex(node);
            if (r==null) r=0;
            if (c==null) c=0;
            if (r==row && c==column) return node;
        }
        return null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
