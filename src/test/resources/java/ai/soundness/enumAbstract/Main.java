import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
        if(Op.ADD.ap(2,3)==5){
            System.out.println("MARK1");
        }
        if(Op.MUL.ap(2,3)==6){
            System.out.println("MARK2");
        }

    }
}
enum Op{ ADD{ int ap(int a,int b){ return a+b; } }, MUL{ int ap(int a,int b){ return a*b; } }; abstract int ap(int a,int b); }