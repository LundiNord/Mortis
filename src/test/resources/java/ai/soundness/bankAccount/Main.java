public class Main {
    public static void main(String[] args) {
        Acc a=new Acc(10);
        Acc b=new Acc(0);
        if(a.move(b,args.length*6)){
            System.out.println("MARK1");
        }else{
            System.out.println("MARK2");
        }
        if(b.bal==6&&a.bal==4){
            System.out.println("MARK3");
        }
        if(a.bal==10){
            System.out.println("MARK4");
        }
        if(a.ops.size()==1){
            System.out.println("MARK5");
        }
    }
}
class Acc{int bal; java.util.List<Integer> ops=new java.util.ArrayList<>(); Acc(int b){bal=b;} boolean move(Acc o,int n){
        if(n>bal){
            return false;
        }
        bal-=n;
        o.bal+=n;
        ops.add(n);
        return true;
}}
