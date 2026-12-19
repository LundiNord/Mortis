public class Main {
    public static void main(String[] args) {
        T t=new T();
        t.ins(5);
        t.ins(3);
        t.ins(8);
        if(t.root.l!=null){
            System.out.println("MARK1");
        }
        if(t.root.r!=null){
            System.out.println("MARK2");
        }
    }
}
class N{int v; N l,r; N(int v){this.v=v;}}
class T{N root; void ins(int v){root=ins(root,v);} N ins(N n,int v){
        if(n==null){
            return new N(v);
        }
        if(v<n.v){
            n.l=ins(n.l,v);
        }else{
            n.r=ins(n.r,v);
        }
        return n;
}}
