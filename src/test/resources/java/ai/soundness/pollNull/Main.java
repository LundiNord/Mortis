import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
Deque<Integer> q=new ArrayDeque<>(); for(int i=0;i<n;i++) q.offer(i); Integer x; int c=0; while((x=q.poll())!=null) c+=x;

        System.out.println("MARK1");
        if(c==3){
            System.out.println("MARK2");
        }
        if(q.peekFirst()==null){
            System.out.println("MARK3");
        }
        if(q.pollLast()==null){
            System.out.println("MARK4");
        }

    }
}
