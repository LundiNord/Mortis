public class Main {
    static int deep(int k){
        int mine=k;
        if(k>0){
            deep(k-1);
        }
        if(mine==2){
            System.out.println("MARK1");
        }
        if(mine==0){
            System.out.println("MARK2");
        }
        return mine;
    }
    public static void main(String[] args) {
        if(deep(2)==2){
            System.out.println("MARK3");
        }
    }
}
