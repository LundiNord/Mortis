public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static boolean result5;
    static int result6;
    static boolean result7;
    static int result8;
    static int result9;

    public static void main(String[] args) {
        int[] a = new int[3];
        result = a[0];                      // elements were unknown instead of 0
        int[][][] cube = new int[2][3][4];
        result2 = cube.length;
        result3 = cube[1].length;
        result4 = cube[1][2].length;        // the third dimension was lost
        boolean[] flags = new boolean[2];
        result5 = flags[1];
        int[][] rows = new int[2][];
        result6 = rows.length;
        Point[] points = new Point[2];
        result7 = points[1] == null;        // was unknown
        Point unknown = create(args.length);
        result8 = 0;
        if (null == unknown) {              // may be null: the then branch is live
            result8 = 1;
        }
        String s = null;
        if (args.length > 5) {
            result9 = s.length();           // crashed the analysis
        }
    }

    static Point create(int n) {
        if (n > 2) {
            return null;
        }
        return new Point();
    }
}

class Point {
    int x;
}
