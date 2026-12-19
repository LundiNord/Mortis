import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
LinkedList<Integer> q=new LinkedList<>(); q.add(n); int c=0; while(q.peek()!=null){ int u=q.remove(); c++; if(u>0&&u<3) q.add(u-1); }

        System.out.println("MARK1");
        if(c==1){
            System.out.println("MARK2");
        }
        if(c==2){
            System.out.println("MARK3");
        }

    }
}
