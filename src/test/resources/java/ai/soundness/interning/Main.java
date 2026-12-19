import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Integer a=1000,b=1000,c=10,d=10;
        if(a!=b){
            System.out.println("MARK1");
        }
        if(c==d){
            System.out.println("MARK2");
        }
        if(a.equals(b)){
            System.out.println("MARK3");
        }
        if(a.intValue()==b){
            System.out.println("MARK4");
        }

    }
}
