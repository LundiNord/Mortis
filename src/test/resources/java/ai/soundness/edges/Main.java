import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
S s=new S(); s.read(n); s.solve();

    }
}
class E{ int d; int c; E(){this(0,0);} E(int d,int c){ this.d=d; this.c=c; } } class S{ HashMap<Integer,Integer> map=new HashMap<Integer,Integer>(); ArrayList<LinkedList<E>> adj=new ArrayList<LinkedList<E>>(); int N; int node(int u){ if(map.containsKey(u)) return map.get(u); else { adj.add(new LinkedList<E>()); int p=map.size(); map.put(u,p); return p; } } void read(int n){ adj.clear(); map.clear(); node(7); int i=0; while(true){ if(i>n) break; int u=node(i*2); int v=node(i+3); i++; adj.get(u).add(new E(v,i)); adj.get(v).add(new E(u,i)); } N=map.size(); } void solve(){ int[][] mat=new int[N][N]; for(int u=0;u<N;u++){ for(E e:adj.get(u)){
 if(e.c>mat[u][e.d]){
        System.out.println("MARK1");
 mat[u][e.d]=e.c; } } }
        System.out.println("MARK2");
 } }