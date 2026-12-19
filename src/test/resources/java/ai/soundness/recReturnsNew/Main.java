import java.util.*;
import java.util.function.*;
public class Main {
static P mk(int k){ return mk(0,k); } static P mk(int i,int k){ P p=new P(); p.x=i; if(i<k) p.n=mk(i+1,k); return p; }
    public static void main(String[] args) throws Exception {
P p=mk(2);
        if(p.x==0){
            System.out.println("MARK1");
        }
        if(p.n.x==1){
            System.out.println("MARK2");
        }
        if(p.n.n.x==2){
            System.out.println("MARK3");
        }
        if(p.n.n.n==null){
            System.out.println("MARK4");
        }

    }
}
class P{ int x; P n; }