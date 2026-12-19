public class Main {
    static void r(B b,int k){
        if(k==0){
            b.v=9;
            return;
        }
        r(b,k-1);
    }
    public static void main(String[] args) {
        B b=new B();
        r(b,2);
        if(b.v==9){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
