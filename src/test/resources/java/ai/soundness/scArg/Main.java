public class Main {
    static int f(int a,boolean b,int c){
        if(a==1&&c==0&&!b){
            System.out.println("MARK1");
        }
        if(a==1&&c==2){
            System.out.println("MARK2");
        }
        return c;
    }
    public static void main(String[] args) {
        int i=0;
        f(1,args.length>0&&(i=2)==2,i);
    }
}
