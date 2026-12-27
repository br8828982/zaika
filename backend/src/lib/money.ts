// Money is integer paise everywhere; format only at the edge.
export const rupees = (paise: number) => `₹${(paise / 100).toFixed(paise % 100 ? 2 : 0)}`;
