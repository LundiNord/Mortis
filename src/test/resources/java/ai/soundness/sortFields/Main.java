import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
R[] r=new R[3]; for(int i=0;i<3;i++) r[i]=new R(i%(n+1),n-i); Arrays.sort(r);

    }
}
class R implements Comparable<R>{ Integer a,b; R(Integer a,Integer b){ this.a=a; this.b=b; } public int compareTo(R q){ if(q.a.equals(a)){
        System.out.println("MARK1");
 return q.b.compareTo(b); } else {
        System.out.println("MARK2");
 return a.compareTo(q.a); } } }