public class Main {
    public static void main(String[] args) {
        B b=new B(); if(args.length>0){b=null;}
        int x=0;
        try{
            x=b.get();
            x=5;
        }catch(NullPointerException e){
            x=1;
        }
        if(x==1){
            System.out.println("MARK1");
        }
    }
}
class B{int v; int get(){return v;}}
