import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Stack;

public class Main {
    static int result;
    static boolean result2;
    static int result3;
    static int result4;
    static int result5;
    static int result6;
    static boolean result7;
    static int result8;
    static boolean result9;
    static int result10;

    public static void main(String[] args) {
        List<Integer> loop = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            loop.add(i);
        }
        result = loop.size();                   // unknown: the loop may add elements
        List<Integer> list = new ArrayList<>();
        list.add(5);
        list.add(7);
        result2 = list.contains(5);             // compared by identity: false
        result3 = list.indexOf(7);
        Deque<Integer> queue = new ArrayDeque<>();
        queue.offer(1);
        queue.offer(2);
        result4 = queue.peek();                 // used stack order: 2
        Stack<Integer> stack = new Stack<>();
        stack.push(1);
        stack.push(2);
        result5 = stack.peek();
        PriorityQueue<Integer> priorityQueue = new PriorityQueue<>();
        priorityQueue.add(9);
        priorityQueue.add(3);
        priorityQueue.add(4);
        result6 = priorityQueue.poll();         // used stack order: 4
        result7 = new ArrayList<>(list).isEmpty();
        Object[] array = list.toArray(new Integer[0]);      // returned the argument: length 0
        result8 = array.length;
        list.removeIf(x -> x > 6);
        result9 = list.isEmpty();               // unknown: removeIf was ignored
        List<Integer> other = new ArrayList<>();
        other.add(1);
        other.stream().filter(x -> x > 3);      // emptied the list
        result10 = other.size();
    }
}
