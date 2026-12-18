import java.util.ArrayList;
import java.util.List;

public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;

    public static void main(String[] args) {
        int[] numbers = new int[] {1, 2};
        int hits = 0;
        for (int x : numbers) {
            if (x == 2) {
                hits = 7;
            }
        }
        result = hits;
        Point a = new Point();
        Point b = new Point();
        Point[] points = new Point[] {a, b};
        for (Point p : points) {
            p.x = 5;
        }
        result2 = a.x;
        result3 = b.x;
        List<Integer> list = new ArrayList<>();
        list.add(3);
        list.add(4);
        int sum = 0;
        for (int v : list) {
            if (v == 4) {
                sum = 1;
            }
        }
        result4 = sum;
    }
}

class Point {
    int x;
}
