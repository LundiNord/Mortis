import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Main {
    static int result;
    static int result2;
    static int result3;
    static int result4;
    static int result5;

    public static void main(String[] args) {
        Deque<Integer> deque = new ArrayDeque<>();
        deque.push(1);
        deque.offer(2);
        deque.addFirst(3);
        result = deque.size();                  // push/offer/addFirst were ignored: 0
        List<Integer> list = new ArrayList<>();
        list.add(1);
        list.add(0, 2);
        result2 = list.size();                  // add(index, e) was ignored: 1
        int before = list.size();
        list.clear();
        result3 = list.size();                  // clear was ignored
        result4 = before;
        list.add(4);
        list.removeIf(x -> x > 3);
        int[] array = new int[3];
        result5 = list.size() + array.length;   // unknown: removeIf was ignored
    }
}
