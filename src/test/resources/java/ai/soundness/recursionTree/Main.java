public class Main {
    public static void main(String[] args) {
        T t=new T(1);
        t.l=new T(2);
        t.r=new T(3);
        if(t.sum()==6){
            System.out.println("MARK1");
        }
        if(t.seen==1&&t.l.seen==1){
            System.out.println("MARK2");
        }
    }
}
class T{int v; int seen; T l,r; T(int v){this.v=v;} int sum(){
        seen++;
        int s=v;
        if(l!=null){
            s+=l.sum();
        }else{
            System.out.println("MARK3");
        }
        if(r!=null){
            s+=r.sum();
        }
        return s;
}}
