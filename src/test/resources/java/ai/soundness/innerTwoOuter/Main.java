import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
O a=new O(1); O b=new O(2); O.I i=a.mk(); O.I j=b.mk(); i.hit();
        if(a.v==11){
            System.out.println("MARK1");
        }
        if(b.v==2){
            System.out.println("MARK2");
        }
        if(j.get()==2){
            System.out.println("MARK3");
        }

    }
}
class O{ int v; O(int v){ this.v=v; } class I{ void hit(){ v+=10; } int get(){ return v; } } I mk(){ return new I(); } }