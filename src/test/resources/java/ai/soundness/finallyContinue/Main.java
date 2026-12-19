import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int c=0; for(int i=0;i<3;i++){ try { if(i==1) continue; c++; } finally { c+=10; } }
        if(c==32){
            System.out.println("MARK1");
        }

    }
}
