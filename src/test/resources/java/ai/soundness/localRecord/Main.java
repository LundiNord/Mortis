import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
record P(int a,int b){ int s(){ return a+b; } } P p=new P(1,2);
        if(p.s()==3){
            System.out.println("MARK1");
        }
        if(p.a()==1){
            System.out.println("MARK2");
        }

    }
}
