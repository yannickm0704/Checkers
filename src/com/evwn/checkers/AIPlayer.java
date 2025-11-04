package com.evwn.checkers;

import java.util.List;

public class AIPlayer {
    public enum Difficulty { EASY, FAIR, HARD }
    private final char myDisc; // 'r' or 'b' (lowercase)
    private final char oppDisc;
    private final int depthLimit;

    public AIPlayer(char myDisc, Difficulty diff) {
        this.myDisc = myDisc;
        this.oppDisc = (myDisc=='r') ? 'b' : 'r';
        this.depthLimit = switch(diff){
            case EASY -> 3;
            case FAIR -> 5;
            case HARD -> 7;
        };
    }

    public char getDisc(){ return myDisc; }

    public Move chooseMove(Board board) {
        int best = Integer.MIN_VALUE;
        Move bestMove = null;
        List<Move> moves = board.getAllLegalMoves(myDisc);
        if (moves.isEmpty()) return null;
        for (Move m : moves) {
            Board copy = board.cloneBoard();
            copy.makeMove(m);
            int score = minimax(copy, depthLimit-1, false, Integer.MIN_VALUE, Integer.MAX_VALUE);
            if (score>best) { best=score; bestMove=m; }
        }
        return bestMove;
    }

    private int minimax(Board b, int depth, boolean maximizing, int alpha, int beta){
        if (b.isTerminal() || depth==0) return evaluate(b);
        if (maximizing){
            int maxEval = Integer.MIN_VALUE;
            List<Move> moves = b.getAllLegalMoves(myDisc);
            if (moves.isEmpty()) return evaluate(b);
            for (Move m : moves){
                Board copy = b.cloneBoard();
                copy.makeMove(m);
                int eval = minimax(copy, depth-1, false, alpha, beta);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta<=alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            List<Move> moves = b.getAllLegalMoves(oppDisc);
            if (moves.isEmpty()) return evaluate(b);
            for (Move m : moves){
                Board copy = b.cloneBoard();
                copy.makeMove(m);
                int eval = minimax(copy, depth-1, true, alpha, beta);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta<=alpha) break;
            }
            return minEval;
        }
    }

    private int evaluate(Board b) {
        // Heuristic: piece difference + king weight + mobility + center control + jump potential
        int myPieces = b.countPieces(myDisc);
        int oppPieces = b.countPieces(oppDisc);
        int myKings = b.countKings(myDisc);
        int oppKings = b.countKings(oppDisc);
        int myMob = b.mobility(myDisc);
        int oppMob = b.mobility(oppDisc);

        int score = 0;
        score += (myPieces - oppPieces) * 100;
        score += (myKings - oppKings) * 250;
        score += (myMob - oppMob) * 5;

        // center control: favor pieces closer to center columns (3,4)
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = b.get(r,c);
            if (p==' ') continue;
            int centerDist = (int) Math.abs(3.5 - c);
            int w = (int)(10 - centerDist*2);
            if (Character.toLowerCase(p)==myDisc) score += w;
            else score -= w;
        }

        // terminal wins/losses strong
        if (b.isTerminal()) {
            char win = b.getWinner();
            if (win==myDisc) return 100000;
            else if (win==oppDisc) return -100000;
            else return 0;
        }
        return score;
    }
}
