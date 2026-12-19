import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
D d=new D(); int r=d.g();
        if(r==6){
            System.out.println("MARK1");
        }

    }
}
interface I{ int f(); default int g(){ return f()+1; } } class D implements I{ public int f(){ return 5; } }