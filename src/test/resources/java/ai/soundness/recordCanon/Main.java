import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P p=new P(-5);
        if(p.a()==0){
            System.out.println("MARK1");
        }

    }
}
record P(int a){ P(int a){ this.a=Math.max(0,a); } }