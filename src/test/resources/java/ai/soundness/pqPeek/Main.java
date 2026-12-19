import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
PriorityQueue<Integer> q=new PriorityQueue<>(); if(n>0) q.add(1);
        if(q.peek()==null){
            System.out.println("MARK1");
        }
        if(q.peek()!=null){
            System.out.println("MARK2");
        }

    }
}
