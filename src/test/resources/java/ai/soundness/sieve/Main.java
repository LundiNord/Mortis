import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
boolean[] c=new boolean[20]; int k=0; for(int i=2;i<20;i++){ if(!c[i]){ k++; for(int j=i*i;j<20;j+=i) c[j]=true; } }
        if(k==8){
            System.out.println("MARK1");
        }

    }
}
