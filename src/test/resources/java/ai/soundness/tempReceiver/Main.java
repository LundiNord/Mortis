public class Main {
    public static void main(String[] args) {
        D d=new D();
        new W(d).go(args.length);
        if(d.n==1){
            System.out.println("MARK1");
        }
        if(d.n==2){
            System.out.println("MARK2");
        }
    }
}
class D{int n;}
class W{D d; W(D d){this.d=d;} void go(int k){
        if(k>0){
            d.n=1;
        }else{
            d.n=2;
        }
}}
