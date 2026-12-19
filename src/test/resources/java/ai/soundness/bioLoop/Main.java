import java.util.*;
public class Main {
static List<Integer>[] graph=mk(); static boolean[] vis=new boolean[3];
static List<Integer>[] mk(){ List<Integer>[] g=new List[3]; for(int i=0;i<3;i++) g[i]=new LinkedList<Integer>(); g[0].add(1); return g; }
static void bfs(int v){ LinkedList<Integer> q=new LinkedList<Integer>(); q.add(v); vis[v]=true; while(q.peek()!=null){ int u=q.remove(); List<Integer> w=graph[u]; for(Integer i: w){ if(!vis[i]){ q.add(i); vis[i]=true; } } }
        System.out.println("MARK2");
 }
static void clean(){ vis[0]=false; }
    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
for(int i=0;i<3;i++){ bfs(i); clean(); }

        System.out.println("MARK1");

    }
}
