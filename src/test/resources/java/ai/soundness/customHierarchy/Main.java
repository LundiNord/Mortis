import java.util.*;
import java.util.function.*;
public class Main {
static void f(int x) throws A { if(x==0) throw new B(); if(x==1) throw new A(); }
    public static void main(String[] args) throws Exception {
int s=0; try { f(args.length); } catch(B e){ s=2; } catch(A e){ s=1; }
        if(s==2){
            System.out.println("MARK1");
        }
        if(s==1){
            System.out.println("MARK2");
        }
        if(s==0){
            System.out.println("MARK3");
        }

    }
}
class A extends Exception{} class B extends A{}