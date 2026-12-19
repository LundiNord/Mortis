import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P a=new P(1); P b=new P(2); P t=a; a=b; b=t; a.x=9;
        if(a.x==9&&b.x==1){
            System.out.println("MARK1");
        }
        if(t.x==1){
            System.out.println("MARK2");
        }

    }
}
class P{ int x; P(int x){ this.x=x; } }