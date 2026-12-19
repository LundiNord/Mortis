public class Main {
    public static void main(String[] args) {
        int x=-5;
        if(args.length>0){
            x=5;
        }
        if(x*x==25){
            System.out.println("MARK1");
        }
        if(Math.abs(x)==5){
            System.out.println("MARK2");
        }
        if(Math.max(x,0)==0){
            System.out.println("MARK3");
        }
        int m=Integer.MAX_VALUE;
        if(args.length>1){
            m=m-1;
        }
        if(m+1<0){
            System.out.println("MARK4");
        }
        if(m+1>0){
            System.out.println("MARK5");
        }
        long l=x;
        if(l*1000000000000L<0){
            System.out.println("MARK6");
        }
    }
}
