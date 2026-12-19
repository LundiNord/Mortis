public class Main {
    static void fill(java.util.List<Integer> l,int k){
        if(k==0){
            return;
        }
        l.add(k);
        fill(l,k-1);
    }
    public static void main(String[] args) {
        java.util.List<Integer> l=new java.util.ArrayList<>();
        fill(l,3);
        if(l.size()==3){
            System.out.println("MARK1");
        }
    }
}
