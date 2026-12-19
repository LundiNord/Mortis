import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
A a=new A(4){ int f(){ return v*2; } };
        if(a.f()==8){
            System.out.println("MARK1");
        }
        if(a.g()==9){
            System.out.println("MARK2");
        }

    }
}
abstract class A{ int v; A(int v){ this.v=v; } abstract int f(); int g(){ return f()+1; } }