public class Main {
    static void f(B b,int k){
        if(k>0){
            b.v=1;
        }else{
            b.v=2;
            throw new RuntimeException();
        }
    }
    public static void main(String[] args) {
        B b=new B();
        try{
            f(b,args.length);
        }catch(RuntimeException e){
            if(b.v==2){
                System.out.println("MARK1");
            }
        }
        if(b.v==1){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
