import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
LinkedList<Integer> q=new LinkedList<Integer>(); q.add(n); while(q.peekFirst()!=null){ q.removeFirst(); for(int k=q.size();k<0;k++) q.add(k); }

        System.out.println("MARK1");

    }
}
