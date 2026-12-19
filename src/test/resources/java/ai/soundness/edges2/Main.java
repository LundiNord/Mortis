import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
ArrayList<LinkedList<E>> adj=new ArrayList<LinkedList<E>>(); for(int i=0;i<3;i++) adj.add(new LinkedList<E>()); for(int i=0;i<n;i++) adj.get(i).add(new E(i+1)); for(int u=0;u<3;u++) for(E e:adj.get(u)){
 if(e.d>1){
        System.out.println("MARK1");
 } else {
        System.out.println("MARK2");
 } }

    }
}
class E{ int d; E(){this(0);} E(int d){ this.d=d; } }