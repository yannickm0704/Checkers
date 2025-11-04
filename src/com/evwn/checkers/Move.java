package com.evwn.checkers;

import java.util.ArrayList;
import java.util.List;

public class Move {
    // list of positions (r,c) that the piece traverses; length >= 2
    private final List<int[]> path = new ArrayList<>();

    public Move(int r1, int c1, int r2, int c2) {
        path.add(new int[]{r1,c1});
        path.add(new int[]{r2,c2});
    }

    public Move(List<int[]> p) {
        path.addAll(p);
    }

    public void addStep(int r, int c) {
        path.add(new int[]{r,c});
    }

    public List<int[]> getPath() {
        return path;
    }

    public int[] from() { return path.get(0); }
    public int[] to() { return path.get(path.size()-1); }

    public boolean isJump() {
        // any step with distance 2 is a jump
        for (int i=0;i<path.size()-1;i++){
            int[] a = path.get(i);
            int[] b = path.get(i+1);
            if (Math.abs(a[0]-b[0])==2) return true;
        }
        return false;
    }

    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        for (int[] p : path) sb.append("(").append(p[0]).append(",").append(p[1]).append(") ");
        return sb.toString();
    }
}
