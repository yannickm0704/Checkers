package com.evwn.checkers;

import java.util.ArrayList;
import java.util.List;

public class Board implements Cloneable {
    // 8x8 board; 'r' red man, 'R' red king, 'b' black man, 'B' black king, ' ' empty
    private final char[][] grid = new char[8][8];

    public Board() {
        init();
    }

    public void init() {
        // empty
        for (int r=0;r<8;r++) for (int c=0;c<8;c++) grid[r][c]=' ';
        // place black (top) on rows 0-2 on dark squares
        for (int r=0;r<3;r++) {
            for (int c=0;c<8;c++) if ((r+c)%2==1) grid[r][c]='b';
        }
        // place red (bottom) on rows 5-7
        for (int r=5;r<8;r++) {
            for (int c=0;c<8;c++) if ((r+c)%2==1) grid[r][c]='r';
        }
    }

    public char get(int r, int c){ return grid[r][c]; }
    public void set(int r, int c, char v){ grid[r][c]=v; }

    public boolean inBounds(int r,int c){ return r>=0 && r<8 && c>=0 && c<8; }

    // Make move (assumes legal)
    public void makeMove(Move m) {
        List<int[]> p = m.getPath();
        int[] src = p.get(0);
        char piece = get(src[0],src[1]);
        set(src[0],src[1],' ');
        for (int i=1;i<p.size();i++){
            int[] s = p.get(i);
            int dr = s[0]-p.get(i-1)[0];
            int dc = s[1]-p.get(i-1)[1];
            if (Math.abs(dr)==2 && Math.abs(dc)==2){
                // capture mid
                int mr = p.get(i-1)[0] + dr/2;
                int mc = p.get(i-1)[1] + dc/2;
                set(mr,mc,' ');
            }
        }
        int[] dest = p.get(p.size()-1);
        // crown?
        if (piece=='r' && dest[0]==0) piece='R';
        if (piece=='b' && dest[0]==7) piece='B';
        set(dest[0],dest[1],piece);
    }

    // Undo move: we can't perfectly undo unless we preserve captured pieces. Simpler approach: callers clone before making move
    // Provide clone instead and use that to undo by restoring previous board

    public List<Move> getAllLegalMoves(char playerDisc) {
        // playerDisc 'r' or 'b' (lowercase identifies side)
        List<Move> captures = new ArrayList<>();
        List<Move> normals = new ArrayList<>();
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = grid[r][c];
            if (p==' ' ) continue;
            if (Character.toLowerCase(p)!=playerDisc) continue;
            // generate
            generateMovesFrom(r,c,p,captures,normals);
        }
        return captures.isEmpty() ? normals : captures; // captures mandatory
    }

    private void generateMovesFrom(int r, int c, char piece, List<Move> captures, List<Move> normals){
        int dir = (Character.toLowerCase(piece)=='r') ? -1 : 1; // r moves up (decreasing row), b moves down
        // for men: two diag single moves; kings both directions
        int[][] steps = new int[][]{{dir,-1},{dir,1}};
        if (Character.isUpperCase(piece)) { // king
            steps = new int[][]{{1,-1},{1,1},{-1,-1},{-1,1}};
        }
        // jumps
        for (int[] s : steps){
            int nr = r + s[0];
            int nc = c + s[1];
            int jr = r + 2*s[0];
            int jc = c + 2*s[1];
            if (inBounds(jr,jc) && inBounds(nr,nc)){
                char mid = grid[nr][nc];
                if (mid!=' ' && Character.toLowerCase(mid)!=Character.toLowerCase(piece) && grid[jr][jc]==' '){
                    // we have a capture; need to explore multi-jumps via DFS
                    List<int[]> path = new ArrayList<>();
                    path.add(new int[]{r,c});
                    path.add(new int[]{jr,jc});
                    Board copy = this.cloneBoard();
                    copy.makeMove(new Move(path));
                    // recursively extend jumps from jr,jc
                    copy.extendJumps(jr,jc,Character.toUpperCase(piece), path, captures);
                }
            }
        }
        // single moves (only if no captures later available - but we'll collect and let caller filter)
        for (int[] s : steps){
            int nr = r + s[0];
            int nc = c + s[1];
            if (inBounds(nr,nc) && grid[nr][nc]==' '){
                Move m = new Move(r,c,nr,nc);
                normals.add(m);
            }
        }
    }

    // helper to extend jump sequences; piece param is char from original (preserve king state not strictly necessary)
    private void extendJumps(int r, int c, char piece, List<int[]> prefix, List<Move> captures){
        boolean extended = false;
        int[][] steps = (Character.isUpperCase(piece)) ? new int[][]{{1,-1},{1,1},{-1,-1},{-1,1}} :
                (Character.toLowerCase(piece)=='r' ? new int[][]{{-1,-1},{-1,1}} : new int[][]{{1,-1},{1,1}});
        for (int[] s : steps){
            int nr = r + s[0];
            int nc = c + s[1];
            int jr = r + 2*s[0];
            int jc = c + 2*s[1];
            if (inBounds(jr,jc) && inBounds(nr,nc)){
                char mid = grid[nr][nc];
                if (mid!=' ' && Character.toLowerCase(mid)!=Character.toLowerCase(piece) && grid[jr][jc]==' '){
                    // perform jump on a cloned board and recurse
                    Board copy = this.cloneBoard();
                    List<int[]> newPath = new ArrayList<>();
                    newPath.addAll(prefix);
                    newPath.add(new int[]{jr,jc});
                    copy.makeMove(new Move(newPath));
                    copy.extendJumps(jr,jc,piece,newPath,captures);
                    extended = true;
                }
            }
        }
        if (!extended){
            // no further jumps, record prefix as a capture move
            captures.add(new Move(prefix));
        }
    }

    public boolean isTerminal() {
        // game over if one side has no pieces or no legal moves
        boolean rExists=false, bExists=false;
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = grid[r][c];
            if (p=='r' || p=='R') rExists=true;
            if (p=='b' || p=='B') bExists=true;
        }
        if (!rExists || !bExists) return true;
        if (getAllLegalMoves('r').isEmpty() || getAllLegalMoves('b').isEmpty()) return true;
        return false;
    }

    public char getWinner() {
        boolean rExists=false, bExists=false;
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = grid[r][c];
            if (p=='r' || p=='R') rExists=true;
            if (p=='b' || p=='B') bExists=true;
        }
        if (rExists && !bExists) return 'r';
        if (!rExists && bExists) return 'b';
        // if both exist but one has no moves
        if (getAllLegalMoves('r').isEmpty() && !getAllLegalMoves('b').isEmpty()) return 'b';
        if (getAllLegalMoves('b').isEmpty() && !getAllLegalMoves('r').isEmpty()) return 'r';
        return ' '; // draw / ongoing
    }

    public Board cloneBoard(){
        Board b = new Board();
        for (int r=0;r<8;r++) for (int c=0;c<8;c++) b.grid[r][c]=this.grid[r][c];
        return b;
    }

    // utility: count pieces, kings, mobility
    public int countPieces(char playerLower) {
        int cnt=0;
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = grid[r][c];
            if (p!=' ' && Character.toLowerCase(p)==playerLower) cnt++;
        }
        return cnt;
    }

    public int countKings(char playerLower) {
        int cnt=0;
        for (int r=0;r<8;r++) for (int c=0;c<8;c++){
            char p = grid[r][c];
            if ((p=='R' || p=='B') && Character.toLowerCase(p)==playerLower) cnt++;
        }
        return cnt;
    }

    public int mobility(char playerLower) {
        return getAllLegalMoves(playerLower).size();
    }

    // For debugging: print board
    public void print() {
        for (int r=0;r<8;r++){
            for (int c=0;c<8;c++){
                System.out.print(grid[r][c]== ' ' ? "." : grid[r][c]);
                System.out.print(" ");
            }
            System.out.println();
        }
        System.out.println();
    }
}
