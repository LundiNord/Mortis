import java.util.*;
import java.util.function.*;
public class Main {
static int f(Object o){ return 1; } static int f(String s){ return 2; } static int g(A a){ return 1; } static int g(B b){ return 2; }
    public static void main(String[] args) throws Exception {
Object o="s"; A a=new B();
        if(f(o)==1){
            System.out.println("MARK1");
        }
        if(f("s")==2){
            System.out.println("MARK2");
        }
        if(g(a)==1){
            System.out.println("MARK3");
        }
        if(g(new B())==2){
            System.out.println("MARK4");
        }

    }
}
class A{} class B extends A{}