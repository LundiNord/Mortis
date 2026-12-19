import java.util.*;
import java.util.function.*;
public class Main {
static void f(int[][] g,int i,int j){ if(i<0||j<0||i>2||j>2||g[i][j]==0) return; g[i][j]=0; f(g,i+1,j); f(g,i-1,j); f(g,i,j+1); f(g,i,j-1); }
    public static void main(String[] args) throws Exception {
int[][] g={{1,1,0},{0,1,0},{0,0,1}}; int c=0; for(int i=0;i<3;i++) for(int j=0;j<3;j++) if(g[i][j]==1){ c++; f(g,i,j); }
        if(c==2){
            System.out.println("MARK1");
        }

    }
}
