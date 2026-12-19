import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P p=new P();
        if(p.a==3){
            System.out.println("MARK1");
        }
        if(p.b==2){
            System.out.println("MARK2");
        }

    }
}
class P{ int a=1; { a=2; b=a; } int b; { a=3; } }