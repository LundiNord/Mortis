import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<P> l=new ArrayList<>(); l.add(new P(3)); l.add(new P(1)); l.sort((a,b)->a.x-b.x);
        if(l.get(0).x==1){
            System.out.println("MARK1");
        }
        if(l.get(1).x==3){
            System.out.println("MARK2");
        }

    }
}
class P{ int x; P(int x){ this.x=x; } }