import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
short s=(short)40000; byte b=(byte)(s>>4); s+=1;
        if(s<0){
            System.out.println("MARK1");
        }
        if(b==-60){
            System.out.println("MARK2");
        }

    }
}
