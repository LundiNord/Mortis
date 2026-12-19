import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int[] a={3,1,2}; for(int i=0;i<3;i++) for(int j=0;j+1<3;j++) if(a[j]>a[j+1]){ int t=a[j]; a[j]=a[j+1]; a[j+1]=t; }
        if(a[0]==1){
            System.out.println("MARK1");
        }
        if(a[2]==3){
            System.out.println("MARK2");
        }

    }
}
