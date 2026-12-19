import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int r=0; for(char c:"a+b".toCharArray()) switch(c){ case '+': r=1; break; default: r+=10; }
        if(r==11){
            System.out.println("MARK1");
        }

    }
}
