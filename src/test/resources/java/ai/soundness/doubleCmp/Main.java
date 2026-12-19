import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
double d=0.1+0.2;
        if(d!=0.3){
            System.out.println("MARK1");
        }
        if(d>0.3){
            System.out.println("MARK2");
        }
        if(0.0==-0.0){
            System.out.println("MARK3");
        }
        if(!Double.valueOf(0.0).equals(-0.0)){
            System.out.println("MARK4");
        }

    }
}
