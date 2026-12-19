public class Main {
    static void w(D d,int k){
        if(k>0){
            System.out.println("MARK3");
        }else{
            d.a=d.b;
        }
    }
    public static void main(String[] args) {
        B x=new B();
        B y=new B();
        x.v=1;
        y.v=2;
        D d=new D();
        d.a=x;
        d.b=y;
        w(d,args.length);
        if(x.v==1){
            System.out.println("MARK1");
        }
        d.a.v=5;
        if(y.v==5){
            System.out.println("MARK2");
        }
        if(y.v==2){
            System.out.println("MARK4");
        }
        if(x.v==5){
            System.out.println("MARK5");
        }
    }
}
class D{B a; B b;}
class B{int v; B next; void inc(){v++;}}
