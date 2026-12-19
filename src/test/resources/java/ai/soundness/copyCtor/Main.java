import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P a=new P(1); P b=new P(a); a.x=5;
        if(b.x==1){
            System.out.println("MARK1");
        }
        if(a.x==5){
            System.out.println("MARK2");
        }

    }
}
class P{ int x; P(int x){ this.x=x; } P(P o){ this(o.x); } }