import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
B b=new B();
        if(b.seen==0){
            System.out.println("MARK1");
        }
        if(b.k==4){
            System.out.println("MARK2");
        }

    }
}
class A{ int seen=-1; A(){ hook(); } void hook(){} } class B extends A{ int k=4; void hook(){ seen=k; } }