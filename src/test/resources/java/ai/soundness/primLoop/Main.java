import java.util.*;
public class Main {
static int min(LinkedList<Integer> g){ int index=0; for(Integer i: g){ index=i; } g.remove(new Integer(index)); return index; }
    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
LinkedList<Integer> l=new LinkedList<Integer>(); for(int i=0;i<n;i++) l.add(i); while(l.peekFirst()!=null){ int u=min(l); }

        System.out.println("MARK1");

    }
}
