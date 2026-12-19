import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
M m=new M(); for(int i=0;i<3;i++) m.step();
        if(m.s==S.OFF){
            System.out.println("MARK1");
        }
        if(m.c==3){
            System.out.println("MARK2");
        }

    }
}
enum S{ ON,OFF } class M{ S s=S.ON; int c; void step(){ c++; s = s==S.ON ? S.OFF : S.ON; } }