import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
P p=new P(5);
        if(p.b()==6){
            System.out.println("MARK1");
        }
        if(new P(1,9).a()==1){
            System.out.println("MARK2");
        }

    }
}
record P(int a,int b){ P(int a){ this(a,a+1); } }